package com.mekatier.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mekatier.core.TierContext;
import mekanism.common.recipe.lookup.IRecipeLookupHandler;
import mekanism.common.recipe.lookup.monitor.RecipeCacheLookupMonitor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Every Mekanism recipe machine (normal machines, factories, the Robit and multiblock data) refreshes and
 * processes its cached recipe through {@code RecipeCacheLookupMonitor#updateAndProcess()}. Wrapping that call
 * tells the recipe caches which machine tier is currently asking for a recipe.
 */
@Mixin(value = RecipeCacheLookupMonitor.class, remap = false)
public abstract class RecipeCacheLookupMonitorMixin {
    @Shadow
    @Final
    private IRecipeLookupHandler<?> handler;

    @WrapMethod(method = "updateAndProcess()Z", remap = false)
    private boolean mekatier$withMachineTier(Operation<Boolean> original) {
        TierContext.push(TierContext.machineMaskOf(this.handler));
        try {
            return original.call();
        } finally {
            TierContext.pop();
        }
    }
}
