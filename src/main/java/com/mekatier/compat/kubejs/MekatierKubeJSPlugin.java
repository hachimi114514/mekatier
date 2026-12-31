package com.mekatier.compat.kubejs;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mekatier.api.RecipeTiers;
import com.mekatier.api.TierRule;
import com.mekatier.core.RecipeTierCache;
import dev.latvian.mods.kubejs.error.KubeRuntimeException;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.recipe.RecipeScriptContext;
import dev.latvian.mods.kubejs.recipe.component.BooleanComponent;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponent;
import dev.latvian.mods.kubejs.recipe.component.StringComponent;
import dev.latvian.mods.kubejs.recipe.schema.RecipeNamespace;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchemaRegistry;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchemaType;
import dev.latvian.mods.kubejs.recipe.schema.function.RecipeFunctionInstance;
import dev.latvian.mods.kubejs.recipe.schema.function.ResolvedRecipeSchemaFunction;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.resources.ResourceLocation;

/**
 * Optional KubeJS integration. Loaded by KubeJS through {@code kubejs.plugins.txt} only when KubeJS itself
 * is installed, so the base mod keeps working without it.
 *
 * <p>Adds three chainable functions to every recipe schema in the {@code mekanism} namespace (provided by
 * KubeJS Mekanism), the {@code mekmm} namespace (More Machine), the {@code evolvedmekanism} namespace
 * (Evolved Mekanism) and the {@code mekanismsun} namespace (Mekanism Sun); the latter three are also the
 * namespaces KubeJS Mekanism Extends ships data-driven schemas for (see its
 * {@code data/<namespace>/kubejs/recipe_schema/*.json}):
 * <ul>
 *   <li>{@code requiredTier('elite')} - minimum factory tier;</li>
 *   <li>{@code autoUpgrade(false)} - disable "higher tiers can also run it" (default true);</li>
 *   <li>{@code allowedTiers(['elite', 'ultimate'])} - explicit list of tiers that can run the recipe.</li>
 * </ul>
 * They write the matching JSON fields into the recipe and also record the rule by recipe id (so it still
 * works if another mod rewrites the recipe JSON).
 *
 * <pre>{@code
 * ServerEvents.recipes(event => {
 *     event.recipes.mekanism.smelting('minecraft:diamond', 'minecraft:glowstone')
 *         .requiredTier('advanced')
 *         .autoUpgrade(false)
 *         .allowedTiers(['advanced', 'elite'])
 * })
 * }</pre>
 */
public class MekatierKubeJSPlugin implements KubeJSPlugin {
    @Override
    public void registerRecipeSchemas(RecipeSchemaRegistry registry) {
        RecipeFunctionInstance requiredTier = new RecipeFunctionInstance(RecipeTiers.FIELD, new RequiredTierFunction());
        RecipeFunctionInstance autoUpgrade = new RecipeFunctionInstance(RecipeTiers.AUTO_UPGRADE_FIELD, new AutoUpgradeFunction());
        RecipeFunctionInstance allowedTiers = new RecipeFunctionInstance(RecipeTiers.ALLOWED_TIERS_FIELD, new AllowedTiersFunction());
        addFunctions(registry.namespace("mekanism"), requiredTier, autoUpgrade, allowedTiers);
        // MekMM (More Machine) recipe schemas live in their own namespace (e.g. provided by KubeJS add-ons);
        // its recipes are Mekanism recipes, so the same chainable functions work on them.
        addFunctions(registry.namespace("mekmm"), requiredTier, autoUpgrade, allowedTiers);
        // Evolved Mekanism recipes (alloying, melting, solidifying, chemixing, fluid combining/alloying, APT).
        // KubeJS gets their schemas from data packs (e.g. KubeJS Mekanism Extends ships
        // data/evolvedmekanism/kubejs/recipe_schema/*.json), which KubeJS loads before calling the plugins'
        // registerRecipeSchemas; any remaining Evolved Mekanism serializer sits in the namespace as an
        // "unknown" schema and accepts the functions as well.
        addFunctions(registry.namespace("evolvedmekanism"), requiredTier, autoUpgrade, allowedTiers);
        // Mekanism Sun recipes (alloying, assemble, transmutation): same story, its schemas are shipped by
        // KubeJS Mekanism Extends under data/mekanismsun/kubejs/recipe_schema/*.json.
        addFunctions(registry.namespace("mekanismsun"), requiredTier, autoUpgrade, allowedTiers);
    }

    private static void addFunctions(RecipeNamespace namespace, RecipeFunctionInstance... functions) {
        for (RecipeSchemaType type : namespace.values()) {
            // Some schemas share the same RecipeSchema instance (parent inheritance); putting the same
            // function again just replaces the identical entry.
            for (RecipeFunctionInstance function : functions) {
                type.schema.function(function);
            }
        }
    }

    /** Writes the rule's fields into the recipe JSON (keeping the JSON tidy). */
    private static void writeRule(RecipeScriptContext cx, TierRule rule) {
        JsonObject json = cx.recipe().json;
        if (json == null) {
            json = new JsonObject();
            cx.recipe().json = json;
        }
        json.addProperty(RecipeTiers.FIELD, tierKey(rule.requiredTier()));
        if (!rule.autoUpgrade()) {
            json.addProperty(RecipeTiers.AUTO_UPGRADE_FIELD, false);
        } else {
            json.remove(RecipeTiers.AUTO_UPGRADE_FIELD);
        }
        if (!rule.autoUpgrade() && rule.allowedMask() != RecipeTiers.ALL_LEVELS_MASK
                && rule.allowedMask() != RecipeTiers.bitOf(rule.requiredTier())) {
            JsonArray array = new JsonArray();
            for (int level = RecipeTiers.MIN_LEVEL; level <= RecipeTiers.MAX_TIER; level++) {
                if (RecipeTiers.maskAllows(rule.allowedMask(), level)) {
                    array.add(tierKey(level));
                }
            }
            json.add(RecipeTiers.ALLOWED_TIERS_FIELD, array);
        } else {
            json.remove(RecipeTiers.ALLOWED_TIERS_FIELD);
        }
        cx.recipe().save();
    }

    /** Serializes a level to its JSON {@code namespace:keyword} form. */
    private static String tierKey(int level) {
        return RecipeTiers.idOf(level).toString();
    }

    private static final class RequiredTierFunction implements ResolvedRecipeSchemaFunction {
        @Override
        public List<RecipeComponent<?>> arguments() {
            return List.of(StringComponent.STRING.instance());
        }

        @Override
        public void execute(RecipeScriptContext cx, List<Object> args) {
            if (args.isEmpty() || args.get(0) == null) {
                throw new KubeRuntimeException(
                        "requiredTier(...) needs a tier in namespace:keyword form, e.g. 'mekanism:basic', "
                                + "'mekanism:none', 'mekanism_extras:absolute', 'evolvedmekanism:quantum' or "
                                + "'mekanism_steam_era:steam'"
                );
            }
            String raw = String.valueOf(args.get(0));
            com.mekatier.api.TierId id = RecipeTiers.parseIdElement(new JsonPrimitive(raw));
            if (id == null) {
                throw new KubeRuntimeException(
                        "Invalid requiredTier '" + raw + "' for recipe " + cx.recipe()
                                + "; expected namespace:keyword such as 'mekanism:basic', 'mekanism_extras:absolute', "
                                + "'evolvedmekanism:quantum' or 'mekanism_steam_era:steam'"
                );
            }
            int tier = id.ordinal();
            String namespace = id.isVanilla() ? "" : id.namespace();
            ResourceLocation recipeId = cx.recipe().getOrCreateId();
            TierRule rule = RecipeTierCache.updateScriptRule(recipeId, old -> {
                if (tier == RecipeTiers.NONE) {
                    return TierRule.DEFAULT;
                }
                int mask;
                if (old.autoUpgrade()) {
                    mask = RecipeTiers.maskForAutoUpgrade(tier);
                } else {
                    int exactOld = old.requiredTier() != RecipeTiers.NONE ? RecipeTiers.bitOf(old.requiredTier()) : 0;
                    mask = (old.allowedMask() != RecipeTiers.ALL_LEVELS_MASK && old.allowedMask() != exactOld)
                            ? old.allowedMask()
                            : RecipeTiers.bitOf(tier);
                }
                return new TierRule(tier, mask, old.autoUpgrade(), namespace);
            });
            writeRule(cx, rule);
        }
    }

    private static final class AutoUpgradeFunction implements ResolvedRecipeSchemaFunction {
        @Override
        public List<RecipeComponent<?>> arguments() {
            return List.of(BooleanComponent.BOOLEAN.instance());
        }

        @Override
        public void execute(RecipeScriptContext cx, List<Object> args) {
            if (args.isEmpty() || args.get(0) == null) {
                throw new KubeRuntimeException("autoUpgrade(...) needs true or false");
            }
            Object arg = args.get(0);
            boolean auto;
            if (arg instanceof Boolean bool) {
                auto = bool;
            } else {
                String raw = String.valueOf(arg).trim().toLowerCase(Locale.ROOT);
                if (raw.equals("true")) {
                    auto = true;
                } else if (raw.equals("false")) {
                    auto = false;
                } else {
                    throw new KubeRuntimeException(
                            "Invalid autoUpgrade '" + arg + "' for recipe " + cx.recipe() + "; expected true or false"
                    );
                }
            }
            ResourceLocation id = cx.recipe().getOrCreateId();
            TierRule rule = RecipeTierCache.updateScriptRule(id, old -> {
                int required = old.requiredTier();
                if (required == RecipeTiers.NONE) {
                    // Explicit "mekanism:none" rule without a requiredTier change: keep the flag so a later
                    // .requiredTier(...) picks it up. With auto upgrade off only "无需" itself is allowed.
                    int noneMask = auto ? RecipeTiers.ALL_LEVELS_MASK : RecipeTiers.bitOf(RecipeTiers.NONE);
                    return new TierRule(RecipeTiers.NONE, noneMask, auto, old.namespace());
                }
                int mask;
                if (auto) {
                    mask = RecipeTiers.maskForAutoUpgrade(required);
                } else {
                    // A mask built by auto-upgrade is discarded (exact tier only); an explicit list already
                    // given while auto-upgrade was off is kept.
                    int exact = RecipeTiers.bitOf(required);
                    mask = (!old.autoUpgrade() && old.allowedMask() != RecipeTiers.ALL_LEVELS_MASK)
                            ? old.allowedMask()
                            : exact;
                }
                return new TierRule(required, mask, auto, old.namespace());
            });
            writeRule(cx, rule);
        }
    }

    private static final class AllowedTiersFunction implements ResolvedRecipeSchemaFunction {
        @Override
        public List<RecipeComponent<?>> arguments() {
            return List.of(StringComponent.STRING.instance().asList());
        }

        @Override
        public void execute(RecipeScriptContext cx, List<Object> args) {
            if (args.isEmpty() || args.get(0) == null) {
                throw new KubeRuntimeException(
                        "allowedTiers(...) needs an array of tiers in namespace:keyword form, e.g. ['mekanism:advanced', 'mekanism:elite']"
                );
            }
            Object arg = args.get(0);
            List<Object> items = new ArrayList<>();
            if (arg instanceof Iterable<?> iterable) {
                for (Object item : iterable) {
                    items.add(item);
                }
            } else if (arg instanceof Object[] array) {
                for (Object item : array) {
                    items.add(item);
                }
            } else {
                items.add(arg);
            }
            if (items.isEmpty()) {
                throw new KubeRuntimeException(
                        "allowedTiers(...) needs at least one tier for recipe " + cx.recipe()
                                + "; expected namespace:keyword such as 'mekanism:advanced'"
                );
            }
            int mask = 0;
            String namespace = "";
            for (Object item : items) {
                com.mekatier.api.TierId id = RecipeTiers.parseIdElement(new JsonPrimitive(String.valueOf(item).trim()));
                if (id == null) {
                    throw new KubeRuntimeException(
                            "Invalid allowedTiers entry '" + item + "' for recipe " + cx.recipe()
                                    + "; expected namespace:keyword such as 'mekanism:advanced'"
                    );
                }
                mask |= RecipeTiers.bitOf(id.ordinal());
                if (!id.isVanilla() && !id.isNone()) {
                    namespace = id.namespace();
                }
            }
            final int finalMask = mask;
            final String finalNamespace = namespace;
            ResourceLocation id = cx.recipe().getOrCreateId();
            TierRule rule = RecipeTierCache.updateScriptRule(id, old -> {
                int required = old.requiredTier();
                if (required == RecipeTiers.NONE || RecipeTiers.isDefaultRule(old)) {
                    required = RecipeTiers.minLevelOfMask(finalMask);
                }
                return new TierRule(required, finalMask, false, finalNamespace);
            });
            writeRule(cx, rule);
        }
    }
}
