package com.mekatier.compat.jei;

import com.mekatier.MekatierMod;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.client.recipe_viewer.jei.MekanismJEI;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mekanism.client.recipe_viewer.type.RecipeViewerRecipeType;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.extensions.IRecipeCategoryDecorator;
import mezz.jei.api.registration.IAdvancedRegistration;
import net.minecraft.resources.ResourceLocation;

/**
 * Optional JEI plugin (JEI discovers it through {@link JeiPlugin}; without JEI this class is never loaded).
 * Registers the required-tier label decorator for every Mekanism recipe category backed by Mekanism recipes.
 */
@JeiPlugin
public final class MekatierJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(MekatierMod.MODID, "jei_plugin");
    /**
     * Recipe-viewer type holders of optional add-ons whose recipes are {@link MekanismRecipe}s and therefore
     * carry the tier fields too. Scanned reflectively so the add-on stays an optional dependency.
     */
    private static final String[] ADDON_RECIPE_TYPE_HOLDERS = {
            // MekMM (More Machine): recycler, planting station, CNC, presser, replicator, ...
            "com.jerry.mekmm.client.recipe_viewer.MoreMachineRecipeViewerRecipeType",
            // Evolved Mekanism: alloying, fluid combining/alloying, chemixing, solidifying, melting, APT.
            // Its recipe viewer types are RVRecipeTypeWrapper records (implement IRecipeViewerRecipeType) and
            // its JEI categories extend Mekanism's HolderRecipeCategory, so MekanismJEI.genericRecipeType()
            // yields the same RecipeType the categories use.
            "fr.iglee42.evolvedmekanism.recipeviewers.EMRecipeViewersTypes",
            // Mekanism Sun: alloying, assemble, transmutation, freeze (its JEI categories also extend
            // Mekanism's HolderRecipeCategory and its recipe types are RVRecipeTypeWrapper records).
            "com.hamburger0abcde.mekanismsun.client.recipe_viewer.type.MSRecipeViewerRecipeTypes"
    };

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerAdvanced(IAdvancedRegistration registration) {
        int count = 0;
        for (Field field : RecipeViewerRecipeType.class.getFields()) {
            if (!Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            Object value;
            try {
                value = field.get(null);
            } catch (ReflectiveOperationException ignored) {
                continue;
            }
            if (!(value instanceof IRecipeViewerRecipeType<?> recipeType)) {
                continue;
            }
            // Only machine recipes: skips the vanilla crafting/smelting aliases and the fake boiler/SPS pages.
            if (!MekanismRecipe.class.isAssignableFrom(recipeType.recipeClass())) {
                continue;
            }
            register(registration, recipeType);
            count++;
        }
        int addonCount = registerAddonRecipeTypes(registration);
        MekatierMod.LOGGER.debug(
                "Registered JEI required-tier decorator for {} Mekanism recipe types and {} add-on recipe types",
                count, addonCount
        );
    }

    /** Registers the decorator for recipe categories of installed optional add-ons (MekMM, Evolved Mekanism, Mekanism Sun). */
    private static int registerAddonRecipeTypes(IAdvancedRegistration registration) {
        int count = 0;
        for (String holderName : ADDON_RECIPE_TYPE_HOLDERS) {
            Class<?> holder;
            try {
                holder = Class.forName(holderName);
            } catch (Throwable ignored) {
                continue; // Optional add-on is not installed.
            }
            for (Field field : holder.getFields()) {
                if (!Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                Object value;
                try {
                    value = field.get(null);
                } catch (Throwable ignored) {
                    continue;
                }
                if (!(value instanceof IRecipeViewerRecipeType<?> recipeType)) {
                    continue;
                }
                Class<?> recipeClass = recipeType.recipeClass();
                if (recipeClass == null || !MekanismRecipe.class.isAssignableFrom(recipeClass)) {
                    continue;
                }
                register(registration, recipeType);
                count++;
            }
        }
        return count;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void register(IAdvancedRegistration registration, IRecipeViewerRecipeType<?> recipeType) {
        RecipeType<?> jeiType = MekanismJEI.genericRecipeType(recipeType);
        registration.addRecipeCategoryDecorator((RecipeType) jeiType, (IRecipeCategoryDecorator) RequiredTierDecorator.INSTANCE);
    }
}
