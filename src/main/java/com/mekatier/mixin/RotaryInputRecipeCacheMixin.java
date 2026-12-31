package com.mekatier.mixin;

import com.mekatier.core.TierContext;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.RotaryRecipe;
import mekanism.common.recipe.lookup.cache.RotaryInputRecipeCache;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tier filtering for the rotary condensentrator recipe cache.
 */
@SuppressWarnings({"rawtypes", "unchecked"})
@Mixin(value = RotaryInputRecipeCache.class, remap = false)
public abstract class RotaryInputRecipeCacheMixin {
    @Inject(
            method = "findFirstRecipe(Lnet/neoforged/neoforge/fluids/FluidStack;Ljava/lang/Iterable;)Lmekanism/api/recipes/RotaryRecipe;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void mekatier$findFirstRecipe(FluidStack input, Iterable recipes, CallbackInfoReturnable<RotaryRecipe> cir) {
        for (Object recipe : recipes) {
            if (TierContext.allowsObject(recipe) && ((RotaryRecipe) recipe).test(input)) {
                cir.setReturnValue((RotaryRecipe) recipe);
                return;
            }
        }
        cir.setReturnValue(null);
    }

    @Inject(
            method = "findFirstRecipe(Lmekanism/api/chemical/ChemicalStack;Ljava/lang/Iterable;)Lmekanism/api/recipes/RotaryRecipe;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void mekatier$findFirstRecipe(ChemicalStack input, Iterable recipes, CallbackInfoReturnable<RotaryRecipe> cir) {
        for (Object recipe : recipes) {
            if (TierContext.allowsObject(recipe) && ((RotaryRecipe) recipe).test(input)) {
                cir.setReturnValue((RotaryRecipe) recipe);
                return;
            }
        }
        cir.setReturnValue(null);
    }
}
