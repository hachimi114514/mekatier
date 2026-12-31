package com.mekatier.mixin;

import com.mekatier.core.PressureUpgrades;
import mekanism.common.tile.interfaces.IUpgradeTile;
import mekanism.common.util.MekanismUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Applies the configured speed and energy multipliers of an installed pressure upgrade to Mekanism's
 * central upgrade formulas. Hooking {@code getTicksD} covers both {@code getTicks} and
 * {@code getOperationsPerTick}; {@code getEnergyPerTick} feeds {@code MachineEnergyContainer}.
 *
 * <p>Uses plain Mixin injects at RETURN so their application is recorded in the Mixin log and can be
 * verified at runtime (the ModLauncher debug log lists every applied handler).
 */
@Mixin(value = MekanismUtils.class, remap = false)
public abstract class MekanismUtilsMixin {
    @Inject(method = "getTicksD", at = @At("RETURN"), cancellable = true)
    private static void mekatier$applyPressureSpeed(IUpgradeTile tile, int baseTicks, CallbackInfoReturnable<Double> cir) {
        double ticks = cir.getReturnValueD();
        double multiplier = PressureUpgrades.speedMultiplier(tile);
        if (multiplier != 1.0D && ticks > 0.0D) {
            cir.setReturnValue(ticks / multiplier);
        }
    }

    @Inject(method = "getEnergyPerTick", at = @At("RETURN"), cancellable = true)
    private static void mekatier$applyPressureEnergy(IUpgradeTile tile, long baseEnergy, CallbackInfoReturnable<Long> cir) {
        long energy = cir.getReturnValue();
        double multiplier = PressureUpgrades.energyMultiplier(tile);
        if (multiplier != 1.0D && energy > 0L) {
            cir.setReturnValue(Math.max(1L, Math.round(energy * multiplier)));
        }
    }
}
