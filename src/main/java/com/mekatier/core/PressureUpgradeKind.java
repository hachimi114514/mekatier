package com.mekatier.core;

import com.mekatier.api.RecipeTiers;
import java.util.Locale;
import mekanism.api.text.EnumColor;
import org.jetbrains.annotations.Nullable;

/**
 * Every pressure upgrade variant the mod knows about.
 *
 * <p>Two families of variants share this enum:
 * <ul>
 *     <li>Per-tier upgrades (fine-grained mode): each one is tied to the factory level it can be
 *     installed on ({@link #sourceLevel()}) and to the level(s) it unlocks ({@link #targetLevel()} plus
 *     any extra steps allowed by the data pack's {@code tier_jump}). {@link #ULTIMATE_OVERCLOCKED} and
 *     {@link #ULTIMATE_ABSOLUTE} are also the two variants used when fine-grained mode is off.</li>
 *     <li>{@link #GENERIC}: the old universal upgrade with no level restriction; registered when
 *     fine-grained mode is off (or explicitly enabled through {@code registerGeneric} while it is on).</li>
 * </ul>
 *
 * <p>All identity information (item path, enum constant name, serialized upgrade name, data pack key
 * and language key suffix) is derived from {@link #dataKey()} so the different layers cannot drift
 * apart. Never reorder or rename constants: the enum name is part of the persisted Upgrade name.
 */
public enum PressureUpgradeKind {
    GENERIC("generic", -1, -1, Family.NONE, EnumColor.ORANGE),
    BASIC("basic", RecipeTiers.BASIC, RecipeTiers.ADVANCED, Family.VANILLA, EnumColor.DARK_GREEN),
    ADVANCED("advanced", RecipeTiers.ADVANCED, RecipeTiers.ELITE, Family.VANILLA, EnumColor.AQUA),
    ELITE("elite", RecipeTiers.ELITE, RecipeTiers.ULTIMATE, Family.VANILLA, EnumColor.PURPLE),
    ULTIMATE_OVERCLOCKED("ultimate_overclocked", RecipeTiers.ULTIMATE, RecipeTiers.OVERCLOCKED, Family.EVOLVED, EnumColor.ORANGE),
    ULTIMATE_ABSOLUTE("ultimate_absolute", RecipeTiers.ULTIMATE, RecipeTiers.ABSOLUTE, Family.EXTRAS, EnumColor.YELLOW),
    ABSOLUTE("absolute", RecipeTiers.ABSOLUTE, RecipeTiers.SUPREME, Family.EXTRAS, EnumColor.YELLOW),
    SUPREME("supreme", RecipeTiers.SUPREME, RecipeTiers.COSMIC, Family.EXTRAS, EnumColor.PINK),
    COSMIC("cosmic", RecipeTiers.COSMIC, RecipeTiers.INFINITE, Family.EXTRAS, EnumColor.PURPLE),
    OVERCLOCKED("overclocked", RecipeTiers.OVERCLOCKED, RecipeTiers.QUANTUM, Family.EVOLVED, EnumColor.RED),
    QUANTUM("quantum", RecipeTiers.QUANTUM, RecipeTiers.DENSE, Family.EVOLVED, EnumColor.INDIGO),
    DENSE("dense", RecipeTiers.DENSE, RecipeTiers.MULTIVERSAL, Family.EVOLVED, EnumColor.AQUA),
    MULTIVERSAL("multiversal", RecipeTiers.MULTIVERSAL, RecipeTiers.CREATIVE, Family.EVOLVED, EnumColor.BRIGHT_PINK),
    /** Steam machines (Mekanism Steam Era): lifts a steam machine to the "无需" ("普通") level. */
    STEAM("steam", RecipeTiers.STEAM, RecipeTiers.NONE, Family.STEAM, EnumColor.WHITE);

    /** Which tier axis a per-tier upgrade climbs within, and the highest level on that axis. */
    public enum Family {
        NONE(RecipeTiers.NONE),
        VANILLA(RecipeTiers.ULTIMATE),
        EXTRAS(RecipeTiers.INFINITE),
        EVOLVED(RecipeTiers.CREATIVE),
        /** Steam climbs to "无需" first; a data pack tier_jump above 1 continues into the vanilla tiers. */
        STEAM(RecipeTiers.ULTIMATE);

        private final int maxLevel;

        Family(int maxLevel) {
            this.maxLevel = maxLevel;
        }

        /** @return the highest machine level reachable within this family. */
        public int maxLevel() {
            return maxLevel;
        }
    }

    private final String dataKey;
    private final int sourceLevel;
    private final int targetLevel;
    private final Family family;
    private final EnumColor color;

    PressureUpgradeKind(String dataKey, int sourceLevel, int targetLevel, Family family, EnumColor color) {
        this.dataKey = dataKey;
        this.sourceLevel = sourceLevel;
        this.targetLevel = targetLevel;
        this.family = family;
        this.color = color;
    }

    /** @return lowercase key used in data pack JSON, lang keys and item ids. */
    public String dataKey() {
        return dataKey;
    }

    /** @return the registry path of the item, e.g. {@code pressurize_upgrade_basic} or {@code pressurize_upgrade}. */
    public String itemPath() {
        return this == GENERIC ? "pressurize_upgrade" : "pressurize_upgrade_" + dataKey;
    }

    /** @return the enum constant name appended to {@code mekanism.api.Upgrade}. */
    public String enumName() {
        return itemPath().toUpperCase(Locale.ROOT);
    }

    /** @return the serialized {@code Upgrade} name; same as the item path. */
    public String serializedName() {
        return itemPath();
    }

    /**
     * @return translation key of the {@code Upgrade} enum constant. Mekanism's upgrade window formats
     * it as {@code gui.mekanism.upgrade} ({@code "%s Upgrade"} / {@code "%s升级"}), so this key must hold
     * the bare name without the "升级"/"Upgrade" suffix (e.g. {@code 基础增压} -> {@code 基础增压升级}).
     */
    public String upgradeLangKey() {
        return "upgrade.mekatier." + dataKey;
    }

    /** @return the factory level this upgrade must be installed on ({@code -1} for generic). */
    public int sourceLevel() {
        return sourceLevel;
    }

    /** @return the first factory level this upgrade unlocks ({@code -1} for generic). */
    public int targetLevel() {
        return targetLevel;
    }

    /** @return the tier family this upgrade belongs to. */
    public Family family() {
        return family;
    }

    /** @return the color shown in Mekanism's upgrade window. */
    public EnumColor color() {
        return color;
    }

    /** @return true when this upgrade is tied to one specific machine level (not the generic one). */
    public boolean isPerTier() {
        return this != GENERIC;
    }

    /** @return true when this variant is the steam pressure upgrade of the Mekanism Steam Era add-on. */
    public boolean isSteam() {
        return this == STEAM;
    }

    /** @return mask of machine levels that may install this upgrade. Generic upgrades fit every factory. */
    public int sourceMask() {
        if (isPerTier()) {
            return RecipeTiers.bitOf(sourceLevel);
        }
        int mask = 0;
        for (int level = RecipeTiers.BASIC; level <= RecipeTiers.MAX_TIER; level++) {
            mask |= RecipeTiers.bitOf(level);
        }
        return mask;
    }

    /** @return the highest level unlocked by one of these upgrades with the given {@code tier_jump}. */
    public int lastGrantedLevel(int tierJump) {
        if (!isPerTier()) {
            return RecipeTiers.NONE;
        }
        int steps = Math.max(1, tierJump);
        return Math.min(family.maxLevel(), targetLevel + steps - 1);
    }

    /** @return mask of the levels granted by this upgrade with the given {@code tier_jump} (0 for generic). */
    public int grantedMask(int tierJump) {
        if (!isPerTier()) {
            return 0;
        }
        int mask = 0;
        int last = lastGrantedLevel(tierJump);
        for (int level = targetLevel; level <= last; level++) {
            mask |= RecipeTiers.bitOf(level);
        }
        return mask;
    }

    /** @return the variant with the given data pack key, or {@code null} when unknown. */
    @Nullable
    public static PressureUpgradeKind byKey(@Nullable String key) {
        if (key == null) {
            return null;
        }
        String normalized = key.trim().toLowerCase(Locale.ROOT);
        for (PressureUpgradeKind kind : values()) {
            if (kind.dataKey.equals(normalized)) {
                return kind;
            }
        }
        return null;
    }
}
