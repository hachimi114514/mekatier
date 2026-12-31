package com.mekatier.mixin;

import com.mekatier.core.TierContext;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import mekanism.api.functions.ConstantPredicates;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.api.recipes.ingredients.InputIngredient;
import mekanism.common.recipe.lookup.cache.SingleInputRecipeCache;
import mekanism.common.recipe.lookup.cache.type.IInputCache;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.TriPredicate;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes the single input recipe cache (smelting, enriching, crushing, sawing, oxidizing, ...) skip recipes whose
 * {@code requiredTier} is higher than the machine currently looking up a recipe.
 *
 * <p>The lookup methods are re-implemented verbatim from Mekanism 10.7.19 with an additional
 * {@link TierContext#allowsObject(Object)} check in every loop.
 */
@SuppressWarnings({"rawtypes", "unchecked"})
@Mixin(value = SingleInputRecipeCache.class, remap = false)
public abstract class SingleInputRecipeCacheMixin {
    @Shadow
    @Final
    private Set complexRecipes;
    @Shadow
    @Final
    private Function inputExtractor;
    @Shadow
    @Final
    private IInputCache cache;

    private void mekatier$ensureCache(Level world) {
        ((AbstractInputRecipeCacheInvoker) this).mekatier$initCacheIfNeeded(world);
    }

    @Inject(
            method = "findFirstRecipe(Ljava/lang/Object;Ljava/lang/Iterable;)Lmekanism/api/recipes/MekanismRecipe;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void mekatier$findFirstRecipe(Object input, Iterable recipes, CallbackInfoReturnable<MekanismRecipe> cir) {
        for (Object recipe : recipes) {
            if (TierContext.allowsObject(recipe) && ((Predicate) recipe).test(input)) {
                cir.setReturnValue((MekanismRecipe) recipe);
                return;
            }
        }
        cir.setReturnValue(null);
    }

    @Inject(
            method = "findTypeBasedRecipe(Lnet/minecraft/world/level/Level;Ljava/lang/Object;)Lmekanism/api/recipes/MekanismRecipe;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void mekatier$findTypeBasedRecipe(Level world, Object input, CallbackInfoReturnable<MekanismRecipe> cir) {
        if (this.cache.isEmpty(input)) {
            cir.setReturnValue(null);
            return;
        }
        this.mekatier$ensureCache(world);
        Object recipe = this.cache.findFirstRecipe(input, ConstantPredicates.alwaysTrue());
        if (recipe == null) {
            for (Object complexRecipe : this.complexRecipes) {
                if (TierContext.allowsObject(complexRecipe)
                        && ((InputIngredient) this.inputExtractor.apply(complexRecipe)).testType(input)) {
                    recipe = complexRecipe;
                    break;
                }
            }
        }
        cir.setReturnValue((MekanismRecipe) recipe);
    }

    @Inject(
            method = "findTypeBasedRecipe(Lnet/minecraft/world/level/Level;Ljava/lang/Object;Ljava/lang/Object;Lnet/neoforged/neoforge/common/util/TriPredicate;)Lmekanism/api/recipes/MekanismRecipe;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void mekatier$findTypeBasedRecipe(
            Level world, Object input, Object data, TriPredicate matchCriteria, CallbackInfoReturnable<MekanismRecipe> cir
    ) {
        if (this.cache.isEmpty(input)) {
            cir.setReturnValue(null);
            return;
        }
        this.mekatier$ensureCache(world);
        for (Object recipe : this.cache.getRecipes(input)) {
            if (TierContext.allowsObject(recipe) && matchCriteria.test(recipe, input, data)) {
                cir.setReturnValue((MekanismRecipe) recipe);
                return;
            }
        }
        for (Object complexRecipe : this.complexRecipes) {
            if (TierContext.allowsObject(complexRecipe)
                    && ((InputIngredient) this.inputExtractor.apply(complexRecipe)).testType(input)
                    && matchCriteria.test(complexRecipe, input, data)) {
                cir.setReturnValue((MekanismRecipe) complexRecipe);
                return;
            }
        }
        cir.setReturnValue(null);
    }

    @Inject(
            method = "findTypeBasedRecipe(Lnet/minecraft/world/level/Level;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Lmekanism/common/recipe/lookup/cache/SingleInputRecipeCache$CheckRecipeType;)Lmekanism/api/recipes/MekanismRecipe;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void mekatier$findTypeBasedRecipe(
            Level world, Object input, Object data1, Object data2, SingleInputRecipeCache.CheckRecipeType matchCriteria,
            CallbackInfoReturnable<MekanismRecipe> cir
    ) {
        if (this.cache.isEmpty(input)) {
            cir.setReturnValue(null);
            return;
        }
        this.mekatier$ensureCache(world);
        for (Object recipe : this.cache.getRecipes(input)) {
            if (TierContext.allowsObject(recipe) && matchCriteria.testType((MekanismRecipe) recipe, input, data1, data2)) {
                cir.setReturnValue((MekanismRecipe) recipe);
                return;
            }
        }
        for (Object complexRecipe : this.complexRecipes) {
            if (TierContext.allowsObject(complexRecipe)
                    && ((InputIngredient) this.inputExtractor.apply(complexRecipe)).testType(input)
                    && matchCriteria.testType((MekanismRecipe) complexRecipe, input, data1, data2)) {
                cir.setReturnValue((MekanismRecipe) complexRecipe);
                return;
            }
        }
        cir.setReturnValue(null);
    }
}
