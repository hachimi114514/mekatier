package com.mekatier.mixin;

import com.mekatier.api.RecipeTierAccess;
import com.mekatier.api.RecipeTiers;
import mekanism.api.recipes.MekanismRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Adds the tier fields to the base class of every Mekanism recipe: the declared {@code requiredTier}, the
 * bitmask of allowed machine levels and the {@code autoUpgrade} flag. The fields live on the recipe instance,
 * so they work for all recipe types (smelting, enriching, crushing, sawing, chemical, ...) without touching
 * their individual serializers.
 */
@Mixin(value = MekanismRecipe.class, remap = false)
public abstract class MekanismRecipeMixin implements RecipeTierAccess {
    @Unique
    private int mekatier$requiredTier = RecipeTiers.defaultRule().requiredTier();
    @Unique
    private int mekatier$allowedMask = RecipeTiers.defaultRule().allowedMask();
    @Unique
    private boolean mekatier$autoUpgrade = true;
    @Unique
    private String mekatier$tierNamespace = "";

    @Override
    public int mekatier$getRequiredTier() {
        return this.mekatier$requiredTier;
    }

    @Override
    public void mekatier$setRequiredTier(int tier) {
        this.mekatier$requiredTier = tier;
    }

    @Override
    public int mekatier$getAllowedMask() {
        return this.mekatier$allowedMask;
    }

    @Override
    public void mekatier$setAllowedMask(int mask) {
        this.mekatier$allowedMask = mask;
    }

    @Override
    public boolean mekatier$isAutoUpgrade() {
        return this.mekatier$autoUpgrade;
    }

    @Override
    public void mekatier$setAutoUpgrade(boolean autoUpgrade) {
        this.mekatier$autoUpgrade = autoUpgrade;
    }

    @Override
    public String mekatier$getTierNamespace() {
        return this.mekatier$tierNamespace;
    }

    @Override
    public void mekatier$setTierNamespace(String namespace) {
        this.mekatier$tierNamespace = namespace == null ? "" : namespace;
    }
}
