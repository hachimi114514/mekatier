package com.mekatier.mixin;

import com.mekatier.core.PressureUpgradeTypes;
import com.mekatier.core.PressureUpgrades;
import mekanism.api.Upgrade;
import mekanism.common.util.UpgradeUtils;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Resolves the item stack for our appended {@code Upgrade} constants. Mekanism's original lookup is
 * a {@code switch} over the vanilla constants only and would throw for the pressure upgrade, breaking
 * the supported-upgrades legend in the GUI and uninstalling upgrades from a machine.
 */
@Mixin(value = UpgradeUtils.class, remap = false)
public abstract class UpgradeUtilsMixin {
    @Inject(method = "getItem", at = @At("HEAD"), cancellable = true)
    private static void mekatier$getPressureItem(Upgrade upgrade, CallbackInfoReturnable<Holder<Item>> cir) {
        Item item = PressureUpgrades.itemForUpgrade(upgrade);
        if (item != null) {
            cir.setReturnValue(BuiltInRegistries.ITEM.wrapAsHolder(item));
        } else if (PressureUpgradeTypes.isPressureUpgrade(upgrade)) {
            // Can only happen when the item itself failed to register (e.g. disabled config); never let
            // Mekanism's ordinal switch see the appended constant.
            cir.setReturnValue(BuiltInRegistries.ITEM.wrapAsHolder(Items.AIR));
        }
    }
}
