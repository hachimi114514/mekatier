package com.mekatier.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mekatier.core.TierContext;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.recipes.MekanismRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Optional compatibility with MekMM's {@code mekaf} advanced factories (factory versions of Mekanism machines
 * that normally have no factory tier): the chemical-to-chemical family. Wraps {@code getRecipeForInput} so
 * sorting and {@code inputProducesOutput} lookups respect the factory tier too
 * (see {@link MekmmMoreMachineFactoryMixin} for the full rationale). Skipped when MekMM is absent.
 */
@Pseudo
@Mixin(targets = "com.jerry.mekaf.common.tile.factory.base.TileEntityChemicalToChemicalFactory", remap = false)
public abstract class MekmmChemicalToChemicalFactoryMixin {
    @WrapMethod(method = "getRecipeForInput", remap = false)
    private MekanismRecipe mekatier$withFactoryTier(
            int process,
            ChemicalStack input,
            IChemicalTank outputTank,
            boolean updateCache,
            Operation<MekanismRecipe> original
    ) {
        TierContext.push(TierContext.machineMaskOf(this));
        try {
            return original.call(process, input, outputTank, updateCache);
        } finally {
            TierContext.pop();
        }
    }
}
