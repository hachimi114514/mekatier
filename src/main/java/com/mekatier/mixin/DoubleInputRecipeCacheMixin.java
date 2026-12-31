package com.mekatier.mixin;

import com.mekatier.core.TierContext;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Function;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.api.recipes.ingredients.InputIngredient;
import mekanism.common.recipe.lookup.cache.DoubleInputRecipeCache;
import mekanism.common.recipe.lookup.cache.type.IInputCache;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tier filtering for the two input recipe cache (metallurgic infuser, combiner, chemical washer, pigment mixer,
 * dissolution chamber, nucleosynthesizer, ...).
 */
@SuppressWarnings({"rawtypes", "unchecked"})
@Mixin(value = DoubleInputRecipeCache.class, remap = false)
public abstract class DoubleInputRecipeCacheMixin {
    @Shadow
    @Final
    private Set complexRecipes;
    @Shadow
    @Final
    private Function inputAExtractor;
    @Shadow
    @Final
    private Function inputBExtractor;
    @Shadow
    @Final
    private IInputCache cacheA;
    @Shadow
    @Final
    private IInputCache cacheB;

    @Inject(
            method = "findFirstRecipe(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Iterable;)Lmekanism/api/recipes/MekanismRecipe;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void mekatier$findFirstRecipe(Object inputA, Object inputB, Iterable recipes, CallbackInfoReturnable<MekanismRecipe> cir) {
        for (Object recipe : recipes) {
            if (TierContext.allowsObject(recipe) && ((BiPredicate) recipe).test(inputA, inputB)) {
                cir.setReturnValue((MekanismRecipe) recipe);
                return;
            }
        }
        cir.setReturnValue(null);
    }

    @Inject(
            method = "findTypeBasedRecipe(Lnet/minecraft/world/level/Level;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Lmekanism/common/recipe/lookup/cache/DoubleInputRecipeCache$CheckRecipeType;)Lmekanism/api/recipes/MekanismRecipe;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void mekatier$findTypeBasedRecipe(
            Level world, Object inputA, Object inputB, Object data, DoubleInputRecipeCache.CheckRecipeType matchCriteria,
            CallbackInfoReturnable<MekanismRecipe> cir
    ) {
        if (this.cacheA.isEmpty(inputA)) {
            cir.setReturnValue(null);
            return;
        }
        ((AbstractInputRecipeCacheInvoker) this).mekatier$initCacheIfNeeded(world);
        if (this.cacheB.isEmpty(inputB)) {
            for (Object recipe : this.cacheA.getRecipes(inputA)) {
                if (TierContext.allowsObject(recipe) && matchCriteria.testType((MekanismRecipe) recipe, inputA, inputB, data)) {
                    cir.setReturnValue((MekanismRecipe) recipe);
                    return;
                }
            }
            for (Object complexRecipe : this.complexRecipes) {
                if (TierContext.allowsObject(complexRecipe)
                        && ((InputIngredient) this.inputAExtractor.apply(complexRecipe)).testType(inputA)
                        && matchCriteria.testType((MekanismRecipe) complexRecipe, inputA, inputB, data)) {
                    cir.setReturnValue((MekanismRecipe) complexRecipe);
                    return;
                }
            }
        } else {
            for (Object recipe : this.cacheA.getRecipes(inputA)) {
                if (TierContext.allowsObject(recipe)
                        && ((InputIngredient) this.inputBExtractor.apply(recipe)).testType(inputB)
                        && matchCriteria.testType((MekanismRecipe) recipe, inputA, inputB, data)) {
                    cir.setReturnValue((MekanismRecipe) recipe);
                    return;
                }
            }
            for (Object complexRecipe : this.complexRecipes) {
                if (TierContext.allowsObject(complexRecipe)
                        && ((InputIngredient) this.inputAExtractor.apply(complexRecipe)).testType(inputA)
                        && ((InputIngredient) this.inputBExtractor.apply(complexRecipe)).testType(inputB)
                        && matchCriteria.testType((MekanismRecipe) complexRecipe, inputA, inputB, data)) {
                    cir.setReturnValue((MekanismRecipe) complexRecipe);
                    return;
                }
            }
        }
        cir.setReturnValue(null);
    }
}
