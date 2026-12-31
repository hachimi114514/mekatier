package com.mekatier.mixin;

import com.mekatier.core.PressureUpgradeSlot;
import mekanism.common.inventory.slot.UpgradeInventorySlot;
import mekanism.common.tile.base.TileEntityMekanism;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Remembers which machine owns this upgrade slot so pressure upgrades can be rejected on machines that
 * have no factory tier.
 */
@Mixin(value = UpgradeInventorySlot.class, remap = false)
public abstract class UpgradeInventorySlotMixin implements PressureUpgradeSlot {
    @Unique
    private TileEntityMekanism mekatier$tile;

    @Override
    @Nullable
    public TileEntityMekanism mekatier$getTile() {
        return this.mekatier$tile;
    }

    @Override
    public void mekatier$setTile(TileEntityMekanism tile) {
        this.mekatier$tile = tile;
    }
}
