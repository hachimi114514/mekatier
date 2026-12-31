package com.mekatier.mixin;

import com.mekatier.core.TierContext;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.common.recipe.lookup.cache.TripleInputRecipeCache;
import net.neoforged.neoforge.common.util.TriPredicate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tier filtering for the three input recipe cache (pressurized reaction chamber).
 */
@SuppressWarnings({"rawtypes", "unchecked"})
@Mixin(value = TripleInputRecipeCache.class, remap = false)
public abstract class TripleInputRecipeCacheMixin {
    @Inject(
            method = "findFirstRecipe(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Iterable;)Lmekanism/api/recipes/MekanismRecipe;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void mekatier$findFirstRecipe(
            Object inputA, Object inputB, Object inputC, Iterable recipes, CallbackInfoReturnable<MekanismRecipe> cir
    ) {
        for (Object recipe : recipes) {
            if (TierContext.allowsObject(recipe) && ((TriPredicate) recipe).test(inputA, inputB, inputC)) {
                cir.setReturnValue((MekanismRecipe) recipe);
                return;
            }
        }
        cir.setReturnValue(null);
    }
}
