package com.mekatier.mixin;

import com.mekatier.core.TierContext;
import java.util.function.Predicate;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.common.recipe.lookup.cache.type.BaseInputCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tier aware predicate variants of {@code BaseInputCache}. These are used by {@code findTypeBasedRecipe} and by
 * a few Mekanism API consumers, so they have to skip recipes that need a higher tier than the current machine.
 */
@SuppressWarnings({"rawtypes", "unchecked"})
@Mixin(value = BaseInputCache.class, remap = false)
public abstract class BaseInputCacheMixin {
    @Shadow
    public abstract Iterable getRecipes(Object input);

    @Inject(
            method = "findFirstRecipe(Ljava/lang/Object;Ljava/util/function/Predicate;)Lmekanism/api/recipes/MekanismRecipe;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void mekatier$findFirstRecipe(Object input, Predicate matchCriteria, CallbackInfoReturnable<MekanismRecipe> cir) {
        for (Object recipe : this.getRecipes(input)) {
            if (TierContext.allowsObject(recipe) && matchCriteria.test(recipe)) {
                cir.setReturnValue((MekanismRecipe) recipe);
                return;
            }
        }
        cir.setReturnValue(null);
    }

    @Inject(
            method = "contains(Ljava/lang/Object;Ljava/util/function/Predicate;)Z",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void mekatier$contains(Object input, Predicate matchCriteria, CallbackInfoReturnable<Boolean> cir) {
        for (Object recipe : this.getRecipes(input)) {
            if (TierContext.allowsObject(recipe) && matchCriteria.test(recipe)) {
                cir.setReturnValue(true);
                return;
            }
        }
        cir.setReturnValue(false);
    }
}
