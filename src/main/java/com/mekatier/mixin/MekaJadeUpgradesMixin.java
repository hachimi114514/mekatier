package com.mekatier.mixin;

import com.mekatier.core.PressureUpgrades;
import mekanism.api.Upgrade;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import snownee.jade.api.ui.IElement;
import snownee.jade.api.ui.IElementHelper;

/**
 * Teaches MekaJadeUpgrades (the Fixed fork that is active when both forks are installed) how to draw
 * the pressure upgrade icon. Its provider already walks {@code Upgrade.values()} and sends the
 * installed counts to the client, so appending the enum constants was enough for the data; only the
 * upgrade-to-item mapping is hard-coded there. Optional: skipped quietly when the addon is absent.
 */
@Pseudo
@Mixin(targets = "com.devdyna.mekajadeupgradefix.client.provider.UpgradeProvider", remap = false)
public abstract class MekaJadeUpgradesMixin {
    @Inject(method = "item", at = @At("HEAD"), cancellable = true, remap = false)
    private void mekatier$pressureUpgradeIcon(Upgrade upgrade, CallbackInfoReturnable<IElement> cir) {
        Item item = PressureUpgrades.itemForUpgrade(upgrade);
        if (item != null) {
            cir.setReturnValue(IElementHelper.get()
                    .item(new ItemStack(item), 0.55F)
                    .size(new Vec2(10.0F, 10.0F))
                    .translate(new Vec2(0.0F, -2.0F))
                    .message(null));
        }
    }
}
