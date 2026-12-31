package com.mekatier.mixin;

import com.mekatier.core.TierContext;
import java.util.function.BiPredicate;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.common.recipe.lookup.cache.EitherSideInputRecipeCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tier filtering for the either side recipe cache (chemical infuser, pigment mixer style recipes).
 */
@SuppressWarnings({"rawtypes", "unchecked"})
@Mixin(value = EitherSideInputRecipeCache.class, remap = false)
public abstract class EitherSideInputRecipeCacheMixin {
    @Inject(
            method = "findFirstRecipe(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Iterable;)Lmekanism/api/recipes/MekanismRecipe;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void mekatier$findFirstRecipe(
            Object inputA, Object inputB, Iterable recipes, CallbackInfoReturnable<MekanismRecipe> cir
    ) {
        for (Object recipe : recipes) {
            if (TierContext.allowsObject(recipe) && ((BiPredicate) recipe).test(inputA, inputB)) {
                cir.setReturnValue((MekanismRecipe) recipe);
                return;
            }
        }
        cir.setReturnValue(null);
    }
}
