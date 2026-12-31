package com.mekatier.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mekatier.core.TierContext;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.recipes.PressurizedReactionRecipe;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Optional compatibility with MekMM's {@code mekaf} advanced pressurized reacting factory. Wraps
 * {@code getRecipeForInput} so sorting and {@code inputProducesOutput} lookups respect the factory tier too
 * (see {@link MekmmMoreMachineFactoryMixin} for the full rationale). Skipped when MekMM is absent.
 */
@Pseudo
@Mixin(targets = "com.jerry.mekaf.common.tile.factory.TileEntityPressurizedReactingFactory", remap = false)
public abstract class MekmmPressurizedReactingFactoryMixin {
    @WrapMethod(method = "getRecipeForInput", remap = false)
    private PressurizedReactionRecipe mekatier$withFactoryTier(
            int process,
            ItemStack input,
            IInventorySlot outputSlot,
            IChemicalTank inputTank,
            boolean updateCache,
            Operation<PressurizedReactionRecipe> original
    ) {
        TierContext.push(TierContext.machineMaskOf(this));
        try {
            return original.call(process, input, outputSlot, inputTank, updateCache);
        } finally {
            TierContext.pop();
        }
    }
}
