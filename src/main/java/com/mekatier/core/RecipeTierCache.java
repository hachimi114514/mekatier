package com.mekatier.core;

import com.mekatier.api.RecipeTierAccess;
import com.mekatier.api.RecipeTiers;
import com.mekatier.api.TierRule;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * Recipe id to {@link TierRule} lookup, shared by the server and the client.
 *
 * <p>Why not just keep the rule on the recipe instance? Because the instance is not always the one that was
 * parsed from the original JSON: on the client recipes are rebuilt from the network codec, and on the server
 * other mods (recipe editors such as ViScriptRecipe, KubeJS add-ons, ...) may rebuild or replace the recipe
 * list after {@code RecipeManager#apply}. Keeping an id-keyed map lets us (re)stamp whatever recipe instances
 * are current, and lets the server tell the client what to display regardless.
 *
 * <p>Two sources feed the map:
 * <ul>
 *   <li>the raw recipe JSON read in {@code RecipeManager#apply} (datapack recipes), and</li>
 *   <li>{@link #updateScriptRule} calls made by the KubeJS integration, which remembers what the script asked
 *       for even if the recipe JSON gets rewritten or re-serialized by another mod.</li>
 * </ul>
 */
public final class RecipeTierCache {
    /** Declared rules by recipe id. Only rules differing from {@link RecipeTiers#defaultRule()} are stored. */
    private static final Map<ResourceLocation, TierRule> RULES = new ConcurrentHashMap<>();
    /** Rules requested from KubeJS scripts, kept as a fallback in case the recipe JSON lost the fields. */
    private static final Map<ResourceLocation, TierRule> SCRIPT_RULES = new ConcurrentHashMap<>();

    private RecipeTierCache() {
    }

    /** @return the rule a KubeJS script has built so far for the id (default rule when none). */
    public static TierRule scriptRule(ResourceLocation id) {
        if (id == null) {
            return RecipeTiers.defaultRule();
        }
        return SCRIPT_RULES.getOrDefault(id, RecipeTiers.defaultRule());
    }

    /**
     * Read-modify-write for the KubeJS script rule of a recipe id.
     *
     * @return the updated rule
     */
    public static TierRule updateScriptRule(ResourceLocation id, UnaryOperator<TierRule> updater) {
        if (id == null) {
            return RecipeTiers.defaultRule();
        }
        TierRule updated = updater.apply(SCRIPT_RULES.getOrDefault(id, RecipeTiers.defaultRule()));
        if (updated == null || RecipeTiers.isDefaultRule(updated)) {
            SCRIPT_RULES.remove(id);
            return RecipeTiers.defaultRule();
        }
        SCRIPT_RULES.put(id, updated);
        return updated;
    }

    /** @return rules recorded by KubeJS scripts since the last recipe load, clearing the pending map. */
    public static Map<ResourceLocation, TierRule> drainScriptRules() {
        if (SCRIPT_RULES.isEmpty()) {
            return Map.of();
        }
        Map<ResourceLocation, TierRule> drained = new HashMap<>(SCRIPT_RULES);
        SCRIPT_RULES.clear();
        return drained;
    }

    /** Replaces the whole rule map (used when the client receives the server's sync payload or on reload). */
    public static void replaceAll(Map<ResourceLocation, TierRule> rules) {
        RULES.clear();
        RULES.putAll(rules);
    }

    /** Adds rules, keeping entries that are not part of this batch. */
    public static void putAll(Map<ResourceLocation, TierRule> rules) {
        RULES.putAll(rules);
    }

    /** @return the rule for the recipe id, or {@link RecipeTiers#defaultRule()} when none was declared. */
    public static TierRule get(ResourceLocation id) {
        TierRule rule = RULES.get(id);
        return rule == null ? RecipeTiers.defaultRule() : rule;
    }

    /** @return a copy of all stored rules. */
    public static Map<ResourceLocation, TierRule> snapshot() {
        return new HashMap<>(RULES);
    }

    /** Copies the cached rule onto the given recipe instance. */
    public static void stamp(RecipeHolder<?> holder) {
        if (holder != null && holder.value() instanceof RecipeTierAccess access) {
            TierRule rule = get(holder.id());
            access.mekatier$setRequiredTier(rule.requiredTier());
            access.mekatier$setAllowedMask(rule.allowedMask());
            access.mekatier$setAutoUpgrade(rule.autoUpgrade());
            access.mekatier$setTierNamespace(rule.namespace());
        }
    }

    /** Copies cached rules onto the given recipe instances. */
    public static void stampAll(Iterable<RecipeHolder<?>> holders) {
        for (RecipeHolder<?> holder : holders) {
            stamp(holder);
        }
    }
}
