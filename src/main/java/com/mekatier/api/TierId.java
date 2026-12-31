package com.mekatier.api;

/**
 * A machine tier identified by its add-on {@link #namespace} and a {@link #level} keyword, decoupled from the
 * flat integer axis used for bitmasks.
 *
 * <p>Vanilla Mekanism owns {@code mekanism:basic/advanced/elite/ultimate}. The Mekanism Extras family
 * (mekanism_extras) and the Evolved Mekanism family (evolvedmekanism) each define their own tiers that sit
 * above {@code ultimate} and must not be mixed up with each other:
 *
 * <table border="1">
 *   <caption>Tier namespaces and their levels</caption>
 *   <tr><th>Namespace</th><th>Keywords (low &rarr; high)</th><th>Axis ordinals</th></tr>
 *   <tr><td>{@code mekanism}</td><td>basic, advanced, elite, ultimate</td><td>0..3</td></tr>
 *   <tr><td>{@code mekanism_extras}</td><td>absolute, supreme, cosmic, infinite</td><td>4..7</td></tr>
 *   <tr><td>{@code evolvedmekanism}</td><td>overclocked, quantum, dense, multiversal, creative</td><td>8..12</td></tr>
 * </table>
 *
 * <p>The two add-on families no longer share ordinals: each level has its own bit on the flat mask axis,
 * so an absolute machine cannot run an overclocked recipe (and vice versa), and auto upgrade never crosses
 * families. {@link #NONE} is the "no factory needed" pseudo tier shared by every namespace.
 *
 * @param namespace  the add-on owning this tier ({@code mekanism}, {@code mekanism_extras}, {@code evolvedmekanism})
 * @param keyword    the canonical lowercase level keyword ({@code basic}, {@code absolute}, {@code overclocked}, ...)
 * @param ordinal    the flat axis position ({@code -1} for none, {@code 0..12} for factories)
 */
public record TierId(String namespace, String keyword, int ordinal) {
    /** Namespace of vanilla Mekanism tiers. */
    public static final String NS_MEKANISM = "mekanism";
    /** Namespace of the Mekanism Extras tiers. */
    public static final String NS_MEKANISM_EXTRAS = "mekanism_extras";
    /** Namespace of the Evolved Mekanism tiers. */
    public static final String NS_EVOLVED_MEKANISM = "evolvedmekanism";
    /** Namespace of the Mekanism Steam Era add-on, which owns the steam tier below "none". */
    public static final String NS_STEAM_ERA = "mekanism_steam_era";

    /** The shared "no factory" tier: namespace {@code mekanism}, keyword {@code none}, ordinal {@code -1}. */
    public static final TierId NONE = new TierId(NS_MEKANISM, "none", RecipeTiers.NONE);
    /** The steam tier: namespace {@code mekanism_steam_era}, keyword {@code steam}, ordinal {@code -2}. */
    public static final TierId STEAM = new TierId(NS_STEAM_ERA, "steam", RecipeTiers.STEAM);

    /** @return true when this tier needs no factory ({@code none}); the steam tier is below that. */
    public boolean isNone() {
        return this.ordinal == RecipeTiers.NONE;
    }

    /** @return true when this tier is the steam tier of the Mekanism Steam Era add-on. */
    public boolean isSteam() {
        return NS_STEAM_ERA.equals(this.namespace);
    }

    /** @return true when this tier belongs to the vanilla Mekanism set (basic..ultimate, or none). */
    public boolean isVanilla() {
        return NS_MEKANISM.equals(this.namespace);
    }

    /** @return true when this tier belongs to the Mekanism Extras family. */
    public boolean isMekanismExtras() {
        return NS_MEKANISM_EXTRAS.equals(this.namespace);
    }

    /** @return true when this tier belongs to the Evolved Mekanism family. */
    public boolean isEvolvedMekanism() {
        return NS_EVOLVED_MEKANISM.equals(this.namespace);
    }

    /** @return the translation key fragment for this tier, e.g. {@code mekanism_extras.absolute}. */
    public String translationKey() {
        return this.namespace + "." + this.keyword;
    }

    @Override
    public String toString() {
        return this.namespace + ":" + this.keyword;
    }
}
