package com.mekatier.mixin;

import com.mekatier.MekatierMod;
import com.mekatier.core.PressureUpgradeSlot;
import com.mekatier.core.PressureUpgradeTypes;
import com.mekatier.core.PressureUpgrades;
import com.mekatier.item.ItemPressureUpgrade;
import mekanism.api.Upgrade;
import mekanism.common.inventory.slot.UpgradeInventorySlot;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.component.TileComponentUpgrade;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hooks for the pressure upgrades now that they are real {@code Upgrade} enum constants.
 *
 * <p>Storage, the 20-tick install in the upgrade slot, syncing to the GUI, saving/loading and the
 * upgrade item dropping with the machine all come from vanilla Mekanism untouched. What is left:
 * <ul>
 *     <li>bind the upgrade slot to its machine (so slot validation can reject pressure upgrades on
 *     non-factory machines / mismatched tiers / wrong variant / full machines);</li>
 *     <li>stop the vanilla install tick when our own rules refuse the upgrade (e.g. the machine already
 *     holds a different variant or the wrong factory tier);</li>
 *     <li>recalculate speed and energy after an install/removal, because vanilla only recalculates
 *     the {@code Upgrade} that changed and the pressure upgrade works through the speed/energy
 *     multipliers in {@link MekanismUtilsMixin};</li>
 * </ul>
 */
@Mixin(value = TileComponentUpgrade.class, remap = false)
public abstract class TileComponentUpgradeMixin {
    @Shadow
    @Final
    private TileEntityMekanism tile;

    @Shadow
    @Final
    private UpgradeInventorySlot upgradeSlot;

    @Shadow
    private int upgradeTicks;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void mekatier$bindOwner(TileEntityMekanism tile, CallbackInfo ci) {
        if (this.upgradeSlot instanceof PressureUpgradeSlot slot) {
            slot.mekatier$setTile(tile);
        }
    }

    @Inject(method = "tickServer", at = @At("HEAD"), cancellable = true)
    private void mekatier$validatePressureUpgrade(CallbackInfo ci) {
        ItemStack stack = this.upgradeSlot.getStack();
        if (stack.getItem() instanceof ItemPressureUpgrade upgrade
                && PressureUpgrades.installReason(this.tile, upgrade.getKind()) != PressureUpgrades.InstallResult.SUCCESS) {
            this.upgradeTicks = 0;
            ci.cancel();
        }
    }

    @Inject(method = "addUpgrades(Lmekanism/api/Upgrade;II)I", at = @At("RETURN"))
    private void mekatier$afterAddUpgrades(Upgrade upgrade, int current, int amount, CallbackInfoReturnable<Integer> cir) {
        int added = cir.getReturnValueI();
        if (added <= 0 || !PressureUpgradeTypes.isPressureUpgrade(upgrade)) {
            return;
        }
        this.tile.recalculateUpgrades(Upgrade.SPEED);
        this.tile.recalculateUpgrades(Upgrade.ENERGY);
        PressureUpgrades.notifyInstalled(this.tile);
        MekatierMod.LOGGER.info("Installed pressure upgrade {} x{} in {} at {}", upgrade.getSerializedName(), added,
                this.tile.getBlockState().getBlock(), this.tile.getBlockPos());
    }

    @Inject(method = "removeUpgrade", at = @At("RETURN"))
    private void mekatier$afterRemoveUpgrade(Upgrade upgrade, boolean all, CallbackInfo ci) {
        if (!PressureUpgradeTypes.isPressureUpgrade(upgrade)) {
            return;
        }
        this.tile.recalculateUpgrades(Upgrade.SPEED);
        this.tile.recalculateUpgrades(Upgrade.ENERGY);
    }
}
