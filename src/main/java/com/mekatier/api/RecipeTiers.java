package com.mekatier.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mekatier.core.PressureUpgrades;
import java.util.Locale;
import mekanism.api.tier.BaseTier;
import net.minecraft.world.item.crafting.Recipe;
import org.jetbrains.annotations.Nullable;

/**
 * Public helpers for reading the optional tier fields of a recipe.
 *
 * <p>Recipe JSON example:
 * <pre>{@code
 * {
 *   "type": "mekanism:smelting",
 *   "input": { "item": "minecraft:iron_ore" },
 *   "output": { "item": "minecraft:iron_ingot" },
 *   "requiredTier": "evolvedmekanism:quantum",
 *   "autoUpgrade": false,
 *   "allowedTiers": ["mekanism_extras:cosmic", "evolvedmekanism:dense"]
 * }
 * }</pre>
 *
 * <p>Fields:
 * <ul>
 *   <li>{@code requiredTier} (alias {@code required_tier}): a tier written as {@code namespace:keyword}
 *       (see {@link TierId}), e.g. {@code "mekanism:basic"} or {@code "evolvedmekanism:quantum"}; the
 *       namespace is mandatory and bare keywords or numbers are not accepted. Missing = the default rule
 *       ({@link #defaultRule()}): "无需" (plain machines and factories, no bare steam machine) when Mekanism
 *       Steam Era is absent, or the steam tier (every machine, including bare steam machines) when it is
 *       installed. An explicit {@code "mekanism:none"} always means the "无需" tier, which is displayed as
 *       "普通" while Mekanism Steam Era is loaded and requires a steam pressure upgrade on steam machines.</li>
 *   <li>{@code autoUpgrade} (alias {@code auto_upgrade}): boolean, default {@code true}. When true, every
 *       factory tier at or above {@code requiredTier} may run the recipe. When false, only the levels listed
 *       in {@code allowedTiers} may run it.</li>
 *   <li>{@code allowedTiers} (alias {@code allowed_tiers}): array of tiers (may include {@code none} for plain
 *       machines). Only used when {@code autoUpgrade} is false; if omitted while {@code autoUpgrade} is false,
 *       only the declared {@code requiredTier} itself is allowed.</li>
 * </ul>
 *
 * <p>{@code basic} and above require a factory; plain (non factory) Mekanism machines cannot run them. The
 * tiers above {@code ultimate} are provided by two separate add-on families that are completely independent
 * (auto upgrade never crosses families, and their machines are not interchangeable):
 * <ul>
 *   <li>{@code mekanism_extras}: absolute / supreme / cosmic / infinite (ordinals 4..7);</li>
 *   <li>{@code evolvedmekanism}: overclocked / quantum / dense / multiversal / creative (ordinals 8..12).</li>
 * </ul>
 * Each level owns its own bit on the mask axis, so an absolute machine can never run an overclocked recipe
 * (or the other way around). Auto upgrade only climbs within the declared family; vanilla tiers
 * (basic..ultimate) are below both add-on families. Evolved Mekanism Extras machines (a hybrid add-on)
 * report a combined capability mask covering both families at the same rank.
 */
public final class RecipeTiers {
    /** Canonical JSON field name. */
    public static final String FIELD = "requiredTier";
    /** Alternative spelling accepted for convenience. */
    public static final String FIELD_ALIAS = "required_tier";
    public static final String AUTO_UPGRADE_FIELD = "autoUpgrade";
    public static final String AUTO_UPGRADE_ALIAS = "auto_upgrade";
    public static final String ALLOWED_TIERS_FIELD = "allowedTiers";
    public static final String ALLOWED_TIERS_ALIAS = "allowed_tiers";

    /**
     * No factory needed: the recipe runs in plain (non factory) Mekanism machines and factories, but not in a
     * bare steam machine. Shown as "无需" normally, or "普通" while Mekanism Steam Era is loaded (where a
     * steam machine needs a steam pressure upgrade to reach this level).
     */
    public static final int NONE = -1;
    /**
     * Steam tier, one level <em>below</em> {@link #NONE}, provided by the optional Mekanism Steam Era add-on
     * ({@code mekanism_steam_era}). While the add-on is loaded this is the default tier of every recipe that
     * does not declare a tier, so a bare steam machine runs ordinary recipes while {@link #NONE} ("普通")
     * recipes need a steam pressure upgrade.
     */
    public static final int STEAM = -2;
    public static final int BASIC = 0;
    public static final int ADVANCED = 1;
    public static final int ELITE = 2;
    public static final int ULTIMATE = 3;
    /** First Mekanism Extras tier above ultimate. */
    public static final int ABSOLUTE = 4;
    public static final int SUPREME = 5;
    public static final int COSMIC = 6;
    public static final int INFINITE = 7;
    /** First Evolved Mekanism tier above ultimate (independent from the Mekanism Extras axis). */
    public static final int OVERCLOCKED = 8;
    public static final int QUANTUM = 9;
    public static final int DENSE = 10;
    public static final int MULTIVERSAL = 11;
    /** Evolved Mekanism's "creative" factory tier (its top tier). */
    public static final int CREATIVE = 12;

    /** Highest known factory tier ({@link #CREATIVE}). */
    public static final int MAX_TIER = CREATIVE;
    /** Lowest known machine level ({@link #STEAM}). */
    public static final int MIN_LEVEL = STEAM;

    /**
     * Returned by {@link #parseElement(JsonElement)} when a value is present but could not be understood.
     * It must never collide with a real machine level, so it sits far below {@link #STEAM}.
     */
    public static final int INVALID = -1000;

    /**
     * Bitmask with every ordinary machine level set: plain machines ({@link #NONE}) plus factories
     * {@code 0..12}. Bit {@code level - STEAM} belongs to machine level {@code level}, so {@code STEAM=-2}
     * owns bit 0, {@code NONE=-1} bit 1 and {@code basic=0} bit 2.
     *
     * <p>The steam bit is deliberately <em>not</em> part of this mask: unrestricted ("无需") recipes do not
     * run on a bare steam machine, they need a steam pressure upgrade (or the steam tier declared on the
     * recipe). See {@link #EVERYTHING_MASK} for the mask that also covers steam.
     */
    public static final int ALL_LEVELS_MASK = ((1 << (MAX_TIER - NONE + 1)) - 1) << (NONE - STEAM);
    /** {@link #ALL_LEVELS_MASK} plus the steam bit: every machine level that exists. */
    public static final int EVERYTHING_MASK = ALL_LEVELS_MASK | (1 << (STEAM - MIN_LEVEL));
    public static final int NO_LEVELS_MASK = 0;

    /**
     * Rule of a recipe that declares no tier at all while Mekanism Steam Era is loaded: the steam tier with
     * auto upgrade, which allows every machine (bare steam machines included).
     */
    public static final TierRule STEAM_DEFAULT_RULE = new TierRule(STEAM, EVERYTHING_MASK, true, TierId.NS_STEAM_ERA);

    /** @return true when the optional Mekanism Steam Era add-on ({@code mekanism_steam_era}) is loaded. */
    public static boolean steamEraLoaded() {
        return PressureUpgrades.steamEraLoaded();
    }

    /**
     * @return the rule used for recipes that declare no tier information: {@link #STEAM_DEFAULT_RULE} when
     *         Mekanism Steam Era is loaded (ordinary recipes are steam tier), otherwise {@link TierRule#DEFAULT}
     *         ("无需": plain machines and factories, no bare steam machine).
     */
    public static TierRule defaultRule() {
        return steamEraLoaded() ? STEAM_DEFAULT_RULE : TierRule.DEFAULT;
    }

    /** @return true when the rule is the current {@link #defaultRule()} (a recipe without tier information). */
    public static boolean isDefaultRule(@Nullable TierRule rule) {
        return rule == null || rule.equals(defaultRule());
    }

    private RecipeTiers() {
    }

    // ------------------------------------------------------------------------------------------------
    // Mask helpers (machine level -1 = plain machine, 0..12 = basic..creative factory)
    // ------------------------------------------------------------------------------------------------

    /** @return the bit representing a machine level ({@code -2..12}); out of range values are clamped. */
    public static int bitOf(int level) {
        int clamped = Math.max(MIN_LEVEL, Math.min(MAX_TIER, level));
        return 1 << (clamped - MIN_LEVEL);
    }

    /**
     * @return mask allowing the required tier and every higher machine that may actually run it:
     *         vanilla tiers allow higher vanilla tiers plus both add-on families (they all sit above
     *         ultimate); Mekanism Extras tiers only climb within Mekanism Extras; Evolved Mekanism tiers
     *         only climb within Evolved Mekanism. Families never cross so, for example, a supreme machine
     *         cannot run an overclocked recipe.
     */
    public static int maskForAutoUpgrade(int requiredTier) {
        if (requiredTier <= STEAM) {
            // Steam is the lowest level there is, so "steam and above" simply means every machine.
            return EVERYTHING_MASK;
        }
        if (requiredTier <= NONE) {
            return ALL_LEVELS_MASK;
        }
        if (requiredTier <= ULTIMATE) {
            return rangeMask(requiredTier, ULTIMATE) | rangeMask(ABSOLUTE, INFINITE) | rangeMask(OVERCLOCKED, CREATIVE);
        }
        if (requiredTier <= INFINITE) {
            return rangeMask(requiredTier, INFINITE);
        }
        return rangeMask(Math.min(requiredTier, CREATIVE), CREATIVE);
    }

    /** @return mask with every level in {@code [from, to]} set (both ends clamped to the axis). */
    private static int rangeMask(int from, int to) {
        int mask = 0;
        int start = Math.max(MIN_LEVEL, from);
        int end = Math.min(MAX_TIER, to);
        for (int level = start; level <= end; level++) {
            mask |= bitOf(level);
        }
        return mask;
    }

    /**
     * Expands a machine capability mask by up to {@code levels} tiers (used by the pressure upgrade).
     *
     * <p>Every level already present keeps itself and climbs within its own family:
     * <ul>
     *     <li>steam ({@code -2}) climbs to {@link #NONE} first and then on like a vanilla level;</li>
     *     <li>vanilla levels {@code basic..ultimate} climb up to {@code ultimate}; any remaining steps
     *     continue into the add-on families allowed by the parameters;</li>
     *     <li>Mekanism Extras levels {@code absolute..infinite} climb towards {@code infinite};</li>
     *     <li>Evolved Mekanism levels {@code overclocked..creative} climb towards {@code creative}.</li>
     * </ul>
     * For example an ultimate machine ({@code ultimate}, 3) with one level of jump and Evolved Mekanism
     * allowed gains {@code overclocked} (8) but never {@code absolute} (4); with Mekanism Extras allowed
     * instead it gains {@code absolute} (4) but never {@code overclocked} (8). A steam machine with one
     * level of jump gains {@code none} (plain machine level), which is what the steam pressure upgrade does.
     *
     * @param baseMask     the machine's base capabilities
     * @param levels       how many tiers above the machine's own tier may be used
     * @param allowExtras  whether crossing ultimate may enter the Mekanism Extras family
     * @param allowEvolved whether crossing ultimate may enter the Evolved Mekanism family
     * @return the base mask plus every boosted level bit
     */
    public static int boostedMask(int baseMask, int levels, boolean allowExtras, boolean allowEvolved) {
        if (levels <= 0 || baseMask == NO_LEVELS_MASK) {
            return baseMask;
        }
        int result = baseMask;
        for (int level = MIN_LEVEL; level <= MAX_TIER; level++) {
            if ((baseMask & bitOf(level)) == 0) {
                continue;
            }
            if (level <= ULTIMATE) {
                int stepsToUltimate = ULTIMATE - level;
                int climb = Math.min(levels, stepsToUltimate);
                if (climb > 0) {
                    result |= rangeMask(level + 1, level + climb);
                }
                int remaining = levels - climb;
                if (remaining > 0) {
                    if (allowExtras) {
                        result |= rangeMask(ABSOLUTE, Math.min(INFINITE, ABSOLUTE + remaining - 1));
                    }
                    if (allowEvolved) {
                        result |= rangeMask(OVERCLOCKED, Math.min(CREATIVE, OVERCLOCKED + remaining - 1));
                    }
                }
            } else if (level <= INFINITE) {
                result |= rangeMask(level + 1, Math.min(INFINITE, level + levels));
            } else {
                result |= rangeMask(level + 1, Math.min(CREATIVE, level + levels));
            }
        }
        return result;
    }

    /** @return the lowest machine level set in the mask, or {@link #NONE} when the mask is empty. */
    public static int minLevelOfMask(int mask) {
        for (int level = MIN_LEVEL; level <= MAX_TIER; level++) {
            if ((mask & bitOf(level)) != 0) {
                return level;
            }
        }
        return NONE;
    }

    /** @return true when the mask allows a machine at the given level ({@code -2..12}). */
    public static boolean maskAllows(int mask, int level) {
        return (mask & bitOf(level)) != 0;
    }

    /**
     * Combines the raw parsed fields into a {@link TierRule}.
     *
     * @param allowedMask      mask parsed from {@code allowedTiers} (0 when absent)
     * @param allowedMaskValid false when {@code allowedTiers} contained something invalid (ignored)
     */
    public static TierRule buildRule(int requiredTier, boolean autoUpgrade, int allowedMask, boolean allowedMaskValid) {
        return buildRule(requiredTier, autoUpgrade, allowedMask, allowedMaskValid, "");
    }

    /**
     * Builds a rule, remembering the add-on {@code namespace} that owns the required tier. The namespace is
     * only meaningful for the display layer (JEI name set); filtering still uses the flat ordinal mask.
     */
    public static TierRule buildRule(int requiredTier, boolean autoUpgrade, int allowedMask, boolean allowedMaskValid, String namespace) {
        int explicitMask = allowedMaskValid ? (allowedMask & EVERYTHING_MASK) : 0;
        if (requiredTier == STEAM) {
            // Steam recipes: with auto upgrade every machine at or above steam may run them (which is every
            // machine); with an explicit list only the listed levels may.
            int mask;
            if (autoUpgrade) {
                mask = EVERYTHING_MASK;
            } else if (explicitMask != 0) {
                mask = explicitMask;
            } else {
                mask = bitOf(STEAM);
            }
            return new TierRule(STEAM, mask, autoUpgrade, namespace);
        }
        if (requiredTier <= NONE) {
            if (!autoUpgrade) {
                // Only an explicit list was given (or none at all: only "无需" itself is allowed).
                int mask = explicitMask != 0 ? explicitMask : bitOf(NONE);
                return new TierRule(minLevelOfMask(mask), mask, false, namespace);
            }
            return TierRule.DEFAULT;
        }
        int mask;
        if (autoUpgrade) {
            mask = maskForAutoUpgrade(requiredTier);
        } else if (explicitMask != 0) {
            mask = explicitMask;
        } else {
            mask = bitOf(requiredTier);
        }
        return new TierRule(requiredTier, mask, autoUpgrade, namespace);
    }

    // ------------------------------------------------------------------------------------------------
    // Recipe instance accessors
    // ------------------------------------------------------------------------------------------------

    /**
     * @return the declared minimum tier level of the given recipe ({@link #STEAM} for default recipes while
     *         Mekanism Steam Era is loaded), or {@link #NONE} when nothing was declared.
     */
    public static int getRequiredTier(Recipe<?> recipe) {
        if (recipe instanceof RecipeTierAccess access) {
            return access.mekatier$getRequiredTier();
        }
        return NONE;
    }

    /** @return bitmask of machine levels allowed to run the recipe (all levels when nothing was declared). */
    public static int getAllowedMask(Recipe<?> recipe) {
        if (recipe instanceof RecipeTierAccess access) {
            return access.mekatier$getAllowedMask();
        }
        return ALL_LEVELS_MASK;
    }

    /** @return true when auto upgrade is on (default) or the recipe carries no tier information. */
    public static boolean isAutoUpgrade(Recipe<?> recipe) {
        if (recipe instanceof RecipeTierAccess access) {
            return access.mekatier$isAutoUpgrade();
        }
        return true;
    }

    /** @return true when the recipe only runs on an explicit list of machine levels. */
    public static boolean isRestricted(Recipe<?> recipe) {
        return !isAutoUpgrade(recipe) && getAllowedMask(recipe) != ALL_LEVELS_MASK;
    }

    /** @return the lowest machine level that can run the recipe (for the JEI label). */
    public static int getEffectiveTier(Recipe<?> recipe) {
        return minLevelOfMask(getAllowedMask(recipe));
    }

    /**
     * @return the namespace that owns the recipe's effective tier (derived from the effective level, since
     *         every add-on family now has its own ordinals). Used by JEI to pick the right display name set.
     */
    public static String getEffectiveNamespace(Recipe<?> recipe) {
        return effectiveId(recipe).namespace();
    }

    /** @return the {@link TierId} for any machine level ({@code -2} steam, {@code -1} none, {@code 0..12} factories). */
    public static TierId idOf(int level) {
        if (level == STEAM) {
            return TierId.STEAM;
        }
        if (level <= NONE) {
            return TierId.NONE;
        }
        return switch (level) {
            case BASIC -> new TierId(TierId.NS_MEKANISM, "basic", BASIC);
            case ADVANCED -> new TierId(TierId.NS_MEKANISM, "advanced", ADVANCED);
            case ELITE -> new TierId(TierId.NS_MEKANISM, "elite", ELITE);
            case ULTIMATE -> new TierId(TierId.NS_MEKANISM, "ultimate", ULTIMATE);
            case ABSOLUTE -> new TierId(TierId.NS_MEKANISM_EXTRAS, "absolute", ABSOLUTE);
            case SUPREME -> new TierId(TierId.NS_MEKANISM_EXTRAS, "supreme", SUPREME);
            case COSMIC -> new TierId(TierId.NS_MEKANISM_EXTRAS, "cosmic", COSMIC);
            case INFINITE -> new TierId(TierId.NS_MEKANISM_EXTRAS, "infinite", INFINITE);
            case OVERCLOCKED -> new TierId(TierId.NS_EVOLVED_MEKANISM, "overclocked", OVERCLOCKED);
            case QUANTUM -> new TierId(TierId.NS_EVOLVED_MEKANISM, "quantum", QUANTUM);
            case DENSE -> new TierId(TierId.NS_EVOLVED_MEKANISM, "dense", DENSE);
            case MULTIVERSAL -> new TierId(TierId.NS_EVOLVED_MEKANISM, "multiversal", MULTIVERSAL);
            case CREATIVE -> new TierId(TierId.NS_EVOLVED_MEKANISM, "creative", CREATIVE);
            default -> new TierId(TierId.NS_MEKANISM, "basic", BASIC);
        };
    }

    /**
     * Resolves the {@link TierId} for a machine level. Kept for source compatibility; the namespace argument
     * is no longer needed because each add-on family owns its own ordinals.
     */
    public static TierId idOf(int level, String namespace) {
        return idOf(level);
    }

    /** Resolves the {@link TierId} a recipe's effective tier should display as. */
    public static TierId effectiveId(Recipe<?> recipe) {
        return idOf(getEffectiveTier(recipe));
    }

    /** @return the canonical display name for a recipe's effective tier, respecting its namespace. */
    public static String displayNameOf(Recipe<?> recipe) {
        return effectiveId(recipe).keyword();
    }

    /**
     * @return the canonical lowercase keyword for a level ({@code none}, {@code basic}, {@code advanced},
     *         {@code elite}, {@code ultimate}, {@code absolute}, {@code supreme}, {@code cosmic},
     *         {@code infinite}, {@code overclocked}, {@code quantum}, {@code dense}, {@code multiversal},
     *         {@code creative}). Out of range values fall back to {@code basic}.
     */
    public static String nameOf(int tier) {
        if (tier == STEAM) {
            return "steam";
        }
        return tier <= NONE ? "none" : idOf(tier).keyword();
    }

    /**
     * @return the required tier as a {@link BaseTier}, or {@code null} when the recipe needs no factory
     *         ({@link #NONE}). Tiers above {@link #ULTIMATE} clamp to {@link BaseTier#ULTIMATE} because the
     *         vanilla Mekanism {@code BaseTier} enum only defines basic..ultimate.
     */
    @Nullable
    public static BaseTier getRequiredBaseTier(Recipe<?> recipe) {
        int tier = getEffectiveTier(recipe);
        if (tier < BASIC) {
            return null;
        }
        return BaseTier.getTier(Math.min(tier, ULTIMATE));
    }

    // ------------------------------------------------------------------------------------------------
    // JSON parsing
    // ------------------------------------------------------------------------------------------------

    /** @return true if the raw JSON object carries a {@code requiredTier} field at all. */
    public static boolean hasTierField(JsonObject json) {
        return json.has(FIELD) || json.has(FIELD_ALIAS);
    }

    /** @return true if the raw JSON object carries any of our tier fields. */
    public static boolean hasAnyTierField(JsonObject json) {
        return hasTierField(json)
                || json.has(AUTO_UPGRADE_FIELD) || json.has(AUTO_UPGRADE_ALIAS)
                || json.has(ALLOWED_TIERS_FIELD) || json.has(ALLOWED_TIERS_ALIAS);
    }

    /**
     * Parses the optional tier field.
     *
     * @return {@link #NONE} when the field is absent/null, a value in {@code 0..12} when valid, or
     *         {@link #INVALID} when the value is present but could not be understood.
     */
    public static int parse(JsonObject json) {
        JsonElement element = json.has(FIELD) ? json.get(FIELD) : json.get(FIELD_ALIAS);
        if (element == null || element.isJsonNull()) {
            return NONE;
        }
        return parseElement(element);
    }

    /**
     * Parses the optional {@code autoUpgrade} field.
     *
     * @return {@code null} when the field is absent; otherwise its boolean value, or {@code null} with
     *         {@link #hasAutoUpgradeField(JsonObject)} true when the value is invalid.
     */
    @Nullable
    public static Boolean parseAutoUpgrade(JsonObject json) {
        JsonElement element = json.has(AUTO_UPGRADE_FIELD) ? json.get(AUTO_UPGRADE_FIELD) : json.get(AUTO_UPGRADE_ALIAS);
        if (element == null || element.isJsonNull()) {
            return null;
        }
        if (element instanceof JsonPrimitive primitive) {
            if (primitive.isBoolean()) {
                return primitive.getAsBoolean();
            }
            if (primitive.isString()) {
                String name = primitive.getAsString().trim().toLowerCase(Locale.ROOT);
                if (name.equals("true")) {
                    return Boolean.TRUE;
                }
                if (name.equals("false")) {
                    return Boolean.FALSE;
                }
            }
        }
        return null;
    }

    public static boolean hasAutoUpgradeField(JsonObject json) {
        return json.has(AUTO_UPGRADE_FIELD) || json.has(AUTO_UPGRADE_ALIAS);
    }

    public static JsonElement rawAutoUpgrade(JsonObject json) {
        return json.has(AUTO_UPGRADE_FIELD) ? json.get(AUTO_UPGRADE_FIELD) : json.get(AUTO_UPGRADE_ALIAS);
    }

    public static boolean hasAllowedTiersField(JsonObject json) {
        return json.has(ALLOWED_TIERS_FIELD) || json.has(ALLOWED_TIERS_ALIAS);
    }

    public static JsonElement rawAllowedTiers(JsonObject json) {
        return json.has(ALLOWED_TIERS_FIELD) ? json.get(ALLOWED_TIERS_FIELD) : json.get(ALLOWED_TIERS_ALIAS);
    }

    /**
     * Parses the optional {@code allowedTiers} field: an array (or a single value) of tier names written
     * as {@code namespace:keyword}.
     *
     * @return the mask of listed levels, {@code 0} when the field is absent/null, or {@link #INVALID} when the
     *         value is not an array or contains an unknown tier.
     */
    public static int parseAllowedTiers(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return NO_LEVELS_MASK;
        }
        if (element.isJsonArray()) {
            JsonArray array = element.getAsJsonArray();
            int mask = 0;
            for (JsonElement item : array) {
                int tier = parseElement(item);
                if (tier == INVALID) {
                    return INVALID;
                }
                mask |= bitOf(tier);
            }
            return mask;
        }
        int single = parseElement(element);
        return single == INVALID ? INVALID : bitOf(single);
    }

    /**
     * Parses a tier string. Only the {@code namespace:keyword} form is accepted (e.g.
     * {@code "mekanism:basic"}, {@code "mekanism_extras:absolute"}, {@code "evolvedmekanism:quantum"},
     * {@code "mekanism_steam_era:steam"}, {@code "mekanism:none"}). Bare keywords and numbers are rejected;
     * the namespace must be one of the known ones ({@code mekanism}, {@code mekanism_extras},
     * {@code evolvedmekanism}, {@code mekanism_steam_era}).
     *
     * @return the {@link TierId}, or {@code null} when the string could not be understood.
     */
    @Nullable
    public static TierId parseId(String raw) {
        String name = raw.trim().toLowerCase(Locale.ROOT);
        int colon = name.indexOf(':');
        if (colon <= 0 || colon == name.length() - 1) {
            // A namespace:keyword pair is mandatory; bare keywords and numbers are not accepted.
            return null;
        }
        String namespace = name.substring(0, colon);
        String keyword = name.substring(colon + 1);
        if (!TierId.NS_MEKANISM.equals(namespace)
                && !TierId.NS_MEKANISM_EXTRAS.equals(namespace)
                && !TierId.NS_EVOLVED_MEKANISM.equals(namespace)
                && !TierId.NS_STEAM_ERA.equals(namespace)) {
            return null;
        }
        return resolve(namespace, keyword);
    }

    /** Resolves a keyword within a specific namespace, or {@code null} when the keyword is unknown there. */
    @Nullable
    private static TierId resolve(String namespace, String keyword) {
        return switch (namespace) {
            case TierId.NS_MEKANISM -> switch (keyword) {
                case "none", "no", "no_factory", "无需" -> TierId.NONE;
                case "basic", "base", "基础" -> new TierId(namespace, "basic", BASIC);
                case "advanced", "高级" -> new TierId(namespace, "advanced", ADVANCED);
                case "elite", "精英" -> new TierId(namespace, "elite", ELITE);
                case "ultimate", "终极" -> new TierId(namespace, "ultimate", ULTIMATE);
                default -> null;
            };
            case TierId.NS_MEKANISM_EXTRAS -> switch (keyword) {
                case "absolute", "绝对" -> new TierId(namespace, "absolute", ABSOLUTE);
                case "supreme", "至尊" -> new TierId(namespace, "supreme", SUPREME);
                case "cosmic", "寰宇支配", "寰宇" -> new TierId(namespace, "cosmic", COSMIC);
                case "infinite", "悖论无限", "无限" -> new TierId(namespace, "infinite", INFINITE);
                default -> null;
            };
            case TierId.NS_EVOLVED_MEKANISM -> switch (keyword) {
                case "overclocked", "超频" -> new TierId(namespace, "overclocked", OVERCLOCKED);
                case "quantum", "量子" -> new TierId(namespace, "quantum", QUANTUM);
                case "dense", "致密" -> new TierId(namespace, "dense", DENSE);
                case "multiversal", "多元", "多元宇宙" -> new TierId(namespace, "multiversal", MULTIVERSAL);
                case "creative", "创造" -> new TierId(namespace, "creative", CREATIVE);
                default -> null;
            };
            case TierId.NS_STEAM_ERA -> switch (keyword) {
                case "steam", "蒸汽" -> TierId.STEAM;
                default -> null;
            };
            default -> null;
        };
    }

    /**
     * Parses a tier element: only a string in {@code namespace:keyword} form is accepted (see
     * {@link #parseId(String)}). Numbers and bare keywords are invalid.
     *
     * @return the tier ordinal ({@link #STEAM} for {@code mekanism_steam_era:steam}, {@link #NONE} for
     *         {@code mekanism:none}, {@code 0..12} for tiers), or {@link #INVALID} when the element is not
     *         a valid tier.
     */
    public static int parseElement(JsonElement element) {
        if (element instanceof JsonPrimitive primitive && primitive.isString()) {
            TierId id = parseId(primitive.getAsString());
            return id == null ? INVALID : id.ordinal();
        }
        return INVALID;
    }

    /**
     * Parses a tier element into its {@link TierId} (namespace + keyword + ordinal). Only a string in
     * {@code namespace:keyword} form is accepted; numbers and bare keywords are rejected.
     *
     * @return the parsed tier, or {@code null} when the element is not a valid tier.
     */
    @Nullable
    public static TierId parseIdElement(JsonElement element) {
        if (element instanceof JsonPrimitive primitive && primitive.isString()) {
            return parseId(primitive.getAsString());
        }
        return null;
    }
}
