package com.mekatier.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mekatier.core.TierContext;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.recipes.MekanismRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Optional compatibility with MekMM's {@code mekaf} advanced factories: the chemical-to-item family. Wraps
 * {@code getRecipeForInput} so sorting and {@code inputProducesOutput} lookups respect the factory tier too
 * (see {@link MekmmMoreMachineFactoryMixin} for the full rationale). Skipped when MekMM is absent.
 */
@Pseudo
@Mixin(targets = "com.jerry.mekaf.common.tile.factory.base.TileEntityChemicalToItemFactory", remap = false)
public abstract class MekmmChemicalToItemFactoryMixin {
    @WrapMethod(method = "getRecipeForInput", remap = false)
    private MekanismRecipe mekatier$withFactoryTier(
            int process,
            ChemicalStack input,
            IInventorySlot outputSlot,
            boolean updateCache,
            Operation<MekanismRecipe> original
    ) {
        TierContext.push(TierContext.machineMaskOf(this));
        try {
            return original.call(process, input, outputSlot, updateCache);
        } finally {
            TierContext.pop();
        }
    }
}
