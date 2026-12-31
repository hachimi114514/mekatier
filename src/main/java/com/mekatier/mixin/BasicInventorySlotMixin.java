package com.mekatier.mixin;

import com.mekatier.core.PressureUpgradeSlot;
import com.mekatier.core.PressureUpgrades;
import com.mekatier.item.ItemPressureUpgrade;
import mekanism.api.AutomationType;
import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.inventory.slot.UpgradeInventorySlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Applies the pressure upgrade rules (only factory-tiered machines, one variant per machine, up to
 * {@code maxPerMachine}) to the machine's upgrade input slot. The output slot has no owner machine
 * bound and falls through to Mekanism's own logic so uninstalled upgrades can still be returned.
 */
@Mixin(value = BasicInventorySlot.class, remap = false)
public abstract class BasicInventorySlotMixin {
    @Inject(method = "isItemValid", at = @At("HEAD"), cancellable = true)
    private void mekatier$validatePressureUpgrade(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof UpgradeInventorySlot slot && ((PressureUpgradeSlot) slot).mekatier$getTile() != null
                && stack.getItem() instanceof ItemPressureUpgrade upgrade) {
            cir.setReturnValue(PressureUpgrades.canInstall((PressureUpgradeSlot) slot, upgrade.getKind()));
        }
    }

    @Inject(method = "isItemValidForInsertion", at = @At("HEAD"), cancellable = true)
    private void mekatier$validatePressureUpgradeInsertion(ItemStack stack, AutomationType type, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof UpgradeInventorySlot slot && ((PressureUpgradeSlot) slot).mekatier$getTile() != null
                && stack.getItem() instanceof ItemPressureUpgrade upgrade) {
            cir.setReturnValue(PressureUpgrades.canInstall((PressureUpgradeSlot) slot, upgrade.getKind()));
        }
    }
}
