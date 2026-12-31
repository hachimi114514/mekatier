package com.mekatier.api;

/**
 * Parsed tier rule of one recipe.
 *
 * @param requiredTier declared minimum factory tier ({@link RecipeTiers#STEAM} for the steam tier of the
 *                     Mekanism Steam Era add-on, {@link RecipeTiers#NONE} = no factory needed / "普通" while
 *                     Steam Era is loaded, {@code 0..12})
 * @param allowedMask  bitmask of machine levels that may run the recipe. Bit {@code level + 2} is set for
 *                     {@code level} in {@code -2..12}, where {@code -2} ({@link RecipeTiers#STEAM}) is a steam
 *                     machine, {@code -1} ({@link RecipeTiers#NONE}) is a plain (non factory) Mekanism machine
 *                     and {@code 0..12} are the factory tiers ({@code 0..3} vanilla, {@code 4..7} Mekanism
 *                     Extras, {@code 8..12} Evolved Mekanism).
 * @param autoUpgrade  true = every tier at or above {@code requiredTier} within the same family is allowed
 *                     (default); false = only the levels in {@code allowedMask} are allowed
 * @param namespace    the add-on namespace that owns the required tier ({@code mekanism},
 *                     {@code mekanism_extras} or {@code evolvedmekanism}); {@code null}/empty for none/vanilla.
 */
public record TierRule(int requiredTier, int allowedMask, boolean autoUpgrade, String namespace) {
    /**
     * Unrestricted "no factory needed" rule: plain machines and factories, but not bare steam machines. This
     * is the default rule while Mekanism Steam Era is absent; while it is loaded, recipes without tier fields
     * use {@link RecipeTiers#defaultRule()} (steam tier) instead and this rule is what an explicit
     * {@code "mekanism:none"} ("普通") resolves to.
     */
    public static final TierRule DEFAULT = new TierRule(RecipeTiers.NONE, RecipeTiers.ALL_LEVELS_MASK, true, "");

    /** Backwards-compatible constructor without the namespace (vanilla tiers only). */
    public TierRule(int requiredTier, int allowedMask, boolean autoUpgrade) {
        this(requiredTier, allowedMask, autoUpgrade, "");
    }

    /** @return the effective namespace, defaulting to {@code mekanism} for none/vanilla tiers. */
    public String effectiveNamespace() {
        return (this.namespace == null || this.namespace.isEmpty()) ? TierId.NS_MEKANISM : this.namespace;
    }

    /** @return the lowest machine level that can run the recipe (used for the JEI label). */
    public int effectiveTier() {
        return RecipeTiers.minLevelOfMask(this.allowedMask);
    }

    /** @return true when a machine at the given level ({@code -1..12}) may run the recipe. */
    public boolean allowsLevel(int level) {
        return RecipeTiers.maskAllows(this.allowedMask, level);
    }

    /** @return true when this is the unrestricted "no factory needed" rule ({@link #DEFAULT}). */
    public boolean isDefault() {
        return this.requiredTier == RecipeTiers.NONE
                && this.allowedMask == RecipeTiers.ALL_LEVELS_MASK
                && this.autoUpgrade;
    }

    /** @return true when auto upgrade is off and the allowed levels are an explicit list. */
    public boolean isRestricted() {
        return !this.autoUpgrade && this.allowedMask != RecipeTiers.ALL_LEVELS_MASK;
    }
}
