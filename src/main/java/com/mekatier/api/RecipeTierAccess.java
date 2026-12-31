package com.mekatier.api;

/**
 * Implemented on every {@link mekanism.api.recipes.MekanismRecipe} by a mixin. The mixin adds a few fields to
 * the base recipe class; they default to {@link RecipeTiers#defaultRule()} (steam tier while Mekanism Steam
 * Era is loaded, the unrestricted "无需" rule otherwise) so recipes without tier fields behave as before.
 */
public interface RecipeTierAccess {
    /**
     * @return the declared minimum machine tier level required to run this recipe,
     *         {@link RecipeTiers#NONE} when unset.
     */
    int mekatier$getRequiredTier();

    /**
     * @param tier minimum tier level, {@link RecipeTiers#NONE} or {@code 0..12}.
     */
    void mekatier$setRequiredTier(int tier);

    /**
     * @return bitmask of machine levels allowed to run this recipe (see {@link TierRule#allowedMask()}).
     */
    int mekatier$getAllowedMask();

    /**
     * @param mask bitmask of allowed machine levels; bit {@code level + 1} for level {@code -1..8}.
     */
    void mekatier$setAllowedMask(int mask);

    /**
     * @return true when every tier at or above {@link #mekatier$getRequiredTier()} is allowed (default).
     */
    boolean mekatier$isAutoUpgrade();

    /**
     * @param autoUpgrade false when only the levels in {@link #mekatier$getAllowedMask()} may run the recipe.
     */
    void mekatier$setAutoUpgrade(boolean autoUpgrade);

    /**
     * @return the add-on namespace owning the tier ({@code mekanism_extras}/{@code evolvedmekanism}), or
     *         {@code ""} for none/vanilla. Drives the JEI display name set.
     */
    String mekatier$getTierNamespace();

    /**
     * @param namespace the add-on namespace owning the tier.
     */
    void mekatier$setTierNamespace(String namespace);
}
