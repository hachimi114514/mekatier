package com.mekatier.compat.jei;

import com.mekatier.api.RecipeTiers;
import com.mekatier.api.TierId;
import com.mekatier.core.PressureUpgrades;
import java.util.ArrayList;
import java.util.List;
import mekanism.api.tier.BaseTier;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.category.extensions.IRecipeCategoryDecorator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * Draws a small colored tier label in the bottom-left corner of every Mekanism JEI recipe page:
 * 无需 / 普通 (grey) / 蒸汽 (light blue, Mekanism Steam Era) / 基础 (green) / 高级 (orange-red) / 精英 (blue) /
 * 终极 (purple), plus the Mekanism Extras (绝对/至尊/寰宇支配/悖论无限) and Evolved Mekanism
 * (超频/量子/致密/多元/创造) tiers above ultimate. Hovering over the label shows a tooltip: "无需工厂等级" for
 * 无需 (only while Mekanism Steam Era is absent), "最低所需工厂等级" for every real tier, plus the list of
 * usable machines when auto upgrade is off. While Mekanism Steam Era is loaded, recipes without tier fields
 * default to the steam tier and the "无需" tier is displayed as "普通".
 */
public final class RequiredTierDecorator implements IRecipeCategoryDecorator<Object> {
    public static final RequiredTierDecorator INSTANCE = new RequiredTierDecorator();

    private static final String TOOLTIP_KEY = "mekatier.jei.required_tier.tooltip";
    private static final String NONE_TOOLTIP_KEY = "mekatier.jei.none_tooltip";
    private static final String ALLOWED_TOOLTIP_KEY = "mekatier.jei.allowed_tiers.tooltip";
    private static final String PLAIN_MACHINE_KEY = "mekatier.machine.plain";
    private static final String TIER_KEY_PREFIX = "mekatier.tier.";
    /** Display name of the "none" tier while Mekanism Steam Era is loaded ("普通" / "Normal"). */
    private static final String NORMAL_TIER_KEY = "mekatier.tier.mekanism.normal";
    /** Grey for "no factory tier required". */
    private static final int NONE_COLOR = 0xFFAAAAAA;
    /** Warm bronze orange for the steam tier (Mekanism Steam Era), matching the steam machine textures. */
    private static final int STEAM_COLOR = 0xFFE08F3C;

    /** Mekanism Extras official tier colors (RGB, packed to 0xAARRGGBB). */
    private static final int ABSOLUTE_COLOR = 0xFFEDEE46; // yellow
    private static final int SUPREME_COLOR = 0xFFA60002;  // dark red
    private static final int COSMIC_COLOR = 0xFFE7D4FF;   // light purple
    private static final int INFINITE_COLOR = 0xFF00D93A; // green
    /** Evolved Mekanism tier colors. */
    private static final int OVERCLOCKED_COLOR = 0xFF00DD00; // green
    private static final int QUANTUM_COLOR = 0xFFFC9EFA;     // pink
    private static final int DENSE_COLOR = 0xFFFDF55F;       // yellow
    private static final int MULTIVERSAL_COLOR = 0xFF000000; // black
    private static final int CREATIVE_COLOR = 0xFF000000;    // black

    private RequiredTierDecorator() {
    }

    @Override
    public void draw(Object displayedRecipe, IRecipeCategory<Object> category, IRecipeSlotsView slotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        Recipe<?> recipe = unwrap(displayedRecipe);
        if (recipe == null) {
            return;
        }
        TierId id = RecipeTiers.effectiveId(recipe);
        Font font = Minecraft.getInstance().font;
        Component text = tierName(id);
        Placement placement = place(category, slotsView, font, text);
        graphics.drawString(font, text, placement.x(), placement.y(), colorOf(id), true);
    }

    @Override
    public void decorateTooltips(ITooltipBuilder tooltip, Object displayedRecipe, IRecipeCategory<Object> category, IRecipeSlotsView slotsView, double mouseX, double mouseY) {
        Recipe<?> recipe = unwrap(displayedRecipe);
        if (recipe == null) {
            return;
        }
        TierId id = RecipeTiers.effectiveId(recipe);
        Font font = Minecraft.getInstance().font;
        Component text = tierName(id);
        Placement placement = place(category, slotsView, font, text);
        if (placement.contains(mouseX, mouseY)) {
            // Steam and every real tier use the generic "minimum required tier" tooltip; only the "无需" tier
            // without Mekanism Steam Era keeps its special "no factory tier required" wording.
            String tooltipKey = id.isNone() && !PressureUpgrades.steamEraLoaded() ? NONE_TOOLTIP_KEY : TOOLTIP_KEY;
            tooltip.add(Component.translatable(tooltipKey));
            if (RecipeTiers.isRestricted(recipe)) {
                tooltip.add(Component.translatable(ALLOWED_TOOLTIP_KEY, allowedMachines(recipe)));
            }
        }
    }

    private static Recipe<?> unwrap(Object displayedRecipe) {
        if (displayedRecipe instanceof RecipeHolder<?> holder) {
            return holder.value();
        }
        if (displayedRecipe instanceof Recipe<?> recipe) {
            return recipe;
        }
        return null;
    }

    private static Component tierName(TierId id) {
        if (id.isNone() && PressureUpgrades.steamEraLoaded()) {
            return Component.translatable(NORMAL_TIER_KEY);
        }
        return Component.translatable(TIER_KEY_PREFIX + id.translationKey());
    }

    /** Comma separated list of the machine levels allowed by the recipe (only used when restricted). */
    private static Component allowedMachines(Recipe<?> recipe) {
        int mask = RecipeTiers.getAllowedMask(recipe);
        MutableComponent result = Component.empty();
        boolean first = true;
        for (int level = RecipeTiers.MIN_LEVEL; level <= RecipeTiers.MAX_TIER; level++) {
            if (!RecipeTiers.maskAllows(mask, level)) {
                continue;
            }
            if (!first) {
                result.append(Component.literal("、"));
            }
            first = false;
            result.append(level == RecipeTiers.NONE
                    ? Component.translatable(PLAIN_MACHINE_KEY)
                    : tierName(RecipeTiers.idOf(level)));
        }
        return result;
    }

    private static int colorOf(TierId id) {
        if (id.isSteam()) {
            return STEAM_COLOR;
        }
        if (id.isNone()) {
            return NONE_COLOR;
        }
        if (id.ordinal() <= RecipeTiers.ULTIMATE) {
            BaseTier baseTier = BaseTier.getTier(Math.max(RecipeTiers.BASIC, id.ordinal()));
            return baseTier == null ? 0xFFFFFFFF : baseTier.getPackedColor() | 0xFF000000;
        }
        return switch (id.ordinal()) {
            case RecipeTiers.ABSOLUTE -> ABSOLUTE_COLOR;
            case RecipeTiers.SUPREME -> SUPREME_COLOR;
            case RecipeTiers.COSMIC -> COSMIC_COLOR;
            case RecipeTiers.INFINITE -> INFINITE_COLOR;
            case RecipeTiers.OVERCLOCKED -> OVERCLOCKED_COLOR;
            case RecipeTiers.QUANTUM -> QUANTUM_COLOR;
            case RecipeTiers.DENSE -> DENSE_COLOR;
            case RecipeTiers.MULTIVERSAL -> MULTIVERSAL_COLOR;
            default -> CREATIVE_COLOR;
        };
    }

    /**
     * Bottom-left placement, nudged to the right (or one row up) when an ingredient slot sits in the corner.
     * Uses the area-local coordinate system that JEI passes to category decorators.
     */
    private static Placement place(IRecipeCategory<?> category, IRecipeSlotsView slotsView, Font font, Component text) {
        int textWidth = font.width(text);
        int lineHeight = font.lineHeight;
        int areaWidth = category.getWidth();
        int areaHeight = category.getHeight();

        List<Rect2i> blocked = new ArrayList<>();
        for (IRecipeSlotView slot : slotsView.getSlotViews()) {
            if (slot instanceof IRecipeSlotDrawable drawable) {
                Rect2i rect = drawable.getAreaIncludingBackground();
                blocked.add(new Rect2i(rect.getX() - 1, rect.getY() - 1, rect.getWidth() + 2, rect.getHeight() + 2));
            }
        }

        for (int row = 0; row < 4; row++) {
            int y = areaHeight - lineHeight - row * (lineHeight + 1);
            if (y < 0) {
                break;
            }
            int x = 1;
            while (x + textWidth <= areaWidth - 1) {
                Rect2i hit = firstIntersection(new Rect2i(x, y, textWidth, lineHeight), blocked);
                if (hit == null) {
                    return new Placement(x, y, textWidth, lineHeight);
                }
                x = hit.getX() + hit.getWidth() + 1;
            }
        }
        return new Placement(1, Math.max(0, areaHeight - lineHeight), textWidth, lineHeight);
    }

    private static Rect2i firstIntersection(Rect2i candidate, List<Rect2i> blocked) {
        for (Rect2i rect : blocked) {
            if (candidate.getX() < rect.getX() + rect.getWidth()
                    && rect.getX() < candidate.getX() + candidate.getWidth()
                    && candidate.getY() < rect.getY() + rect.getHeight()
                    && rect.getY() < candidate.getY() + candidate.getHeight()) {
                return rect;
            }
        }
        return null;
    }

    private record Placement(int x, int y, int width, int height) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }
}
