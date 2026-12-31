package com.mekatier.mixin;

import com.mekatier.MekatierConfig;
import com.mekatier.core.PressureUpgradeTypes;
import com.mekatier.core.TierContext;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import mekanism.api.Upgrade;
import mekanism.common.tile.base.TileEntityMekanism;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes factory-tiered machines report the pressure upgrade as a supported upgrade. The upgrade
 * component reads this set while the tile is constructed, so both the upgrade slot validator and
 * the "supported upgrades" legend in the GUI pick it up automatically. Ordinary machines (smelter,
 * enrichment chamber, ...) stay untouched and therefore reject the pressure upgrade.
 */
@Mixin(value = TileEntityMekanism.class, remap = false)
public abstract class TileEntityMekanismMixin {
    @Inject(method = "getSupportedUpgrade", at = @At("RETURN"), cancellable = true)
    private void mekatier$addPressureUpgradeSupport(CallbackInfoReturnable<Set<Upgrade>> cir) {
        if (!MekatierConfig.registerPressureUpgrade() || !TierContext.isTieredMachine(this)) {
            return;
        }
        List<Upgrade> extra = PressureUpgradeTypes.all();
        if (extra.isEmpty()) {
            return;
        }
        Set<Upgrade> original = cir.getReturnValue();
        if (original != null && original.containsAll(extra)) {
            return;
        }
        EnumSet<Upgrade> merged = EnumSet.noneOf(Upgrade.class);
        if (original != null) {
            merged.addAll(original);
        }
        merged.addAll(extra);
        cir.setReturnValue(merged);
    }
}
