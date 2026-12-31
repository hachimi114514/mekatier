package com.mekatier.core;

import mekanism.common.tile.base.TileEntityMekanism;
import org.jetbrains.annotations.Nullable;

/**
 * Duck interface added to {@code UpgradeInventorySlot} by {@code UpgradeInventorySlotMixin}; gives the
 * slot access to the machine that owns it so insertion of pressure upgrades can be validated per machine.
 */
public interface PressureUpgradeSlot {
    @Nullable
    TileEntityMekanism mekatier$getTile();

    void mekatier$setTile(TileEntityMekanism tile);
}
