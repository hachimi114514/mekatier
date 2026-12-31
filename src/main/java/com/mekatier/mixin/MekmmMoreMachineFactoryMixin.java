package com.mekatier.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mekatier.core.TierContext;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.recipes.MekanismRecipe;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Optional compatibility with MekMM's factories for its own machines (Recycler, Planting Station, CNC, Presser,
 * Replicator). Those factories extend {@code TileEntityConfigurableMachine} instead of Mekanism's
 * {@code TileEntityFactory}, so {@link TileEntityFactoryMixin} does not cover their direct lookups.
 *
 * <p>Sorting the inventory and {@code inputProducesOutput} call {@code getRecipeForInput(..., true)}, which can
 * write the found recipe into the lookup monitor's cache. Without the machine's tier context the cache would
 * hand out a recipe above the factory's tier and the machine could actually process it, so push the factory's
 * capability mask around the lookup.
 *
 * <p>{@code @Pseudo} makes Mixin skip this class silently when MekMM is not installed.
 */
@Pseudo
@Mixin(targets = "com.jerry.mekmm.common.tile.factory.TileEntityMoreMachineFactory", remap = false)
public abstract class MekmmMoreMachineFactoryMixin {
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
