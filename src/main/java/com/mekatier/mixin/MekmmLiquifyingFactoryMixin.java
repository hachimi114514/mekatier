package com.mekatier.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mekatier.core.TierContext;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.recipes.basic.BasicItemStackToFluidOptionalItemRecipe;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Optional compatibility with MekMM's {@code mekaf} advanced liquifying factory. Wraps {@code getRecipeForInput}
 * so sorting and {@code inputProducesOutput} lookups respect the factory tier too (see
 * {@link MekmmMoreMachineFactoryMixin} for the full rationale). Skipped when MekMM is absent.
 */
@Pseudo
@Mixin(targets = "com.jerry.mekaf.common.tile.factory.TileEntityLiquifyingFactory", remap = false)
public abstract class MekmmLiquifyingFactoryMixin {
    @WrapMethod(method = "getRecipeForInput", remap = false)
    private BasicItemStackToFluidOptionalItemRecipe mekatier$withFactoryTier(
            int process,
            ItemStack input,
            IInventorySlot outputSlot,
            IExtendedFluidTank outputTank,
            boolean updateCache,
            Operation<BasicItemStackToFluidOptionalItemRecipe> original
    ) {
        TierContext.push(TierContext.machineMaskOf(this));
        try {
            return original.call(process, input, outputSlot, outputTank, updateCache);
        } finally {
            TierContext.pop();
        }
    }
}
