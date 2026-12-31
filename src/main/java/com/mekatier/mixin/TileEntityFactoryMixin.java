package com.mekatier.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mekatier.core.TierContext;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.common.tile.factory.TileEntityFactory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Factories also look recipes up directly while auto-sorting their inventory ({@code getRecipeForInput} is used
 * by both {@code sortInventory} and {@code inputProducesOutput}). Those lookups must respect the factory tier
 * as well, otherwise sorting could pick a recipe the factory cannot run.
 */
@Mixin(value = TileEntityFactory.class, remap = false)
public abstract class TileEntityFactoryMixin {
    @WrapMethod(method = "getRecipeForInput", remap = false)
    private MekanismRecipe mekatier$withFactoryTier(
            int process,
            ItemStack fallbackInput,
            IInventorySlot outputSlot,
            IInventorySlot secondaryOutputSlot,
            boolean updateCache,
            Operation<MekanismRecipe> original
    ) {
        TierContext.push(TierContext.machineMaskOf(this));
        try {
            return original.call(process, fallbackInput, outputSlot, secondaryOutputSlot, updateCache);
        } finally {
            TierContext.pop();
        }
    }
}
