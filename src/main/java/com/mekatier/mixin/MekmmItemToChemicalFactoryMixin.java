package com.mekatier.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mekatier.core.TierContext;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.recipes.MekanismRecipe;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Optional compatibility with MekMM's {@code mekaf} advanced factories: the item-to-chemical family (e.g. the
 * dissolving factory). Wraps {@code getRecipeForInput} so sorting and {@code inputProducesOutput} lookups
 * respect the factory tier too (see {@link MekmmMoreMachineFactoryMixin} for the full rationale). Skipped when
 * MekMM is absent.
 */
@Pseudo
@Mixin(targets = "com.jerry.mekaf.common.tile.factory.base.TileEntityItemToChemicalFactory", remap = false)
public abstract class MekmmItemToChemicalFactoryMixin {
    @WrapMethod(method = "getRecipeForInput", remap = false)
    private MekanismRecipe mekatier$withFactoryTier(
            int process,
            ItemStack input,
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
