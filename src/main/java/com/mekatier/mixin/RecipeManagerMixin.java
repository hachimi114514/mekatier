package com.mekatier.mixin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mekatier.MekatierMod;
import com.mekatier.api.RecipeTierAccess;
import com.mekatier.api.RecipeTiers;
import com.mekatier.api.TierId;
import com.mekatier.api.TierRule;
import com.mekatier.core.RecipeTierCache;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * After the vanilla recipe manager finished loading all recipe JSONs, read the optional tier fields
 * ({@code requiredTier}, {@code autoUpgrade}, {@code allowedTiers}) of every recipe and store the resulting
 * {@link TierRule} in {@link RecipeTierCache} (by recipe id) and on the parsed recipe instances.
 *
 * <p>Mekanism's codecs silently ignore unknown keys, so reading the raw JSON here is all that is needed to
 * support the extra fields without replacing any of Mekanism's serializers. The id-keyed cache makes the rule
 * survive recipe rebuilds: on the client recipes are rebuilt from the network codec, and on the server other
 * mods (recipe editors, KubeJS add-ons, ...) may replace the recipe list after {@code apply}.
 */
@Mixin(value = RecipeManager.class, remap = false)
public abstract class RecipeManagerMixin {
    @Shadow
    @Final
    private Map<ResourceLocation, RecipeHolder<?>> byName;

    @Inject(
            method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("RETURN"),
            remap = false
    )
    private void mekatier$attachRequiredTiers(
            Map<ResourceLocation, JsonElement> recipes, ResourceManager resourceManager, ProfilerFiller profiler, CallbackInfo ci
    ) {
        Map<ResourceLocation, TierRule> declared = new HashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : recipes.entrySet()) {
            JsonElement element = entry.getValue();
            if (element == null || !element.isJsonObject()) {
                continue;
            }
            JsonObject json = element.getAsJsonObject();
            if (!RecipeTiers.hasAnyTierField(json)) {
                continue;
            }
            int tier = RecipeTiers.parse(json);
            String tierNamespace = "";
            if (tier == RecipeTiers.INVALID) {
                Object raw = json.has(RecipeTiers.FIELD) ? json.get(RecipeTiers.FIELD) : json.get(RecipeTiers.FIELD_ALIAS);
                MekatierMod.LOGGER.warn(
                        "Recipe {} has an invalid '{}' value ({}); expected namespace:keyword such as 'mekanism:basic', "
                                + "'mekanism:none', 'mekanism_extras:absolute', 'evolvedmekanism:quantum' or "
                                + "'mekanism_steam_era:steam'. Treating it as basic.",
                        entry.getKey(), RecipeTiers.FIELD, raw
                );
                tier = RecipeTiers.BASIC;
            } else if (tier != RecipeTiers.NONE) {
                // Remember which add-on namespace declared the tier (kept on the rule for API consumers;
                // display and filtering derive the family from the level's own ordinals).
                JsonElement rawTier = json.has(RecipeTiers.FIELD) ? json.get(RecipeTiers.FIELD) : json.get(RecipeTiers.FIELD_ALIAS);
                TierId parsedId = RecipeTiers.parseIdElement(rawTier);
                if (parsedId != null && !parsedId.isVanilla()) {
                    tierNamespace = parsedId.namespace();
                }
            }
            boolean autoUpgrade = true;
            if (RecipeTiers.hasAutoUpgradeField(json)) {
                Boolean parsed = RecipeTiers.parseAutoUpgrade(json);
                if (parsed == null) {
                    MekatierMod.LOGGER.warn(
                            "Recipe {} has an invalid '{}' value ({}); expected true or false. Treating it as true.",
                            entry.getKey(), RecipeTiers.AUTO_UPGRADE_FIELD, RecipeTiers.rawAutoUpgrade(json)
                    );
                } else {
                    autoUpgrade = parsed;
                }
            }
            int allowedMask = 0;
            boolean allowedValid = true;
            if (RecipeTiers.hasAllowedTiersField(json)) {
                allowedMask = RecipeTiers.parseAllowedTiers(RecipeTiers.rawAllowedTiers(json));
                if (allowedMask == RecipeTiers.INVALID) {
                    MekatierMod.LOGGER.warn(
                            "Recipe {} has an invalid '{}' value ({}); expected an array of namespace:keyword tiers such as 'mekanism:advanced'. Ignoring the list.",
                            entry.getKey(), RecipeTiers.ALLOWED_TIERS_FIELD, RecipeTiers.rawAllowedTiers(json)
                    );
                    allowedMask = 0;
                    allowedValid = false;
                }
            }
            TierRule rule = RecipeTiers.buildRule(tier, autoUpgrade, allowedMask, allowedValid, tierNamespace);
            if (rule.equals(TierRule.DEFAULT) && !RecipeTiers.hasTierField(json)) {
                // Only auxiliary fields (autoUpgrade / allowedTiers) were present without a requiredTier: the
                // recipe still has no tier restriction, so it follows the default rule (steam while Steam Era
                // is loaded, "无需" otherwise) instead of becoming an explicit "无需" ("普通") rule.
                rule = RecipeTiers.defaultRule();
            }
            if (!RecipeTiers.isDefaultRule(rule)) {
                declared.put(entry.getKey(), rule);
            }
        }

        // Fallback for recipes created from KubeJS scripts: remember what the chained functions asked for, in
        // case the recipe JSON that reaches the recipe manager was rewritten or re-serialized without the fields.
        int fromScript = 0;
        for (Map.Entry<ResourceLocation, TierRule> entry : RecipeTierCache.drainScriptRules().entrySet()) {
            if (this.byName.containsKey(entry.getKey()) && !declared.containsKey(entry.getKey())) {
                declared.put(entry.getKey(), entry.getValue());
                fromScript++;
            }
        }

        RecipeTierCache.replaceAll(declared);
        // Stamp every recipe instance from the id-keyed cache (not only the ones declared in this pass), so
        // instances rebuilt by other mods still receive the rule that was recorded for their id.
        int stamped = 0;
        for (RecipeHolder<?> holder : this.byName.values()) {
            if (holder.value() instanceof RecipeTierAccess access) {
                TierRule rule = RecipeTierCache.get(holder.id());
                access.mekatier$setRequiredTier(rule.requiredTier());
                access.mekatier$setAllowedMask(rule.allowedMask());
                access.mekatier$setAutoUpgrade(rule.autoUpgrade());
                access.mekatier$setTierNamespace(rule.namespace());
                if (!RecipeTiers.isDefaultRule(rule)) {
                    stamped++;
                }
            }
        }
        MekatierMod.LOGGER.info(
                "Loaded {} recipe tier rule(s){}",
                stamped,
                fromScript > 0 ? " (" + fromScript + " from KubeJS scripts)" : ""
        );
    }

    /**
     * Recipes are (re)built outside of {@code apply} in several situations: the client receives them through
     * {@code ClientboundUpdateRecipesPacket}, and some mods replace the recipe list on the server after
     * {@code apply} (e.g. recipe editors that re-apply their overrides). Re-stamp the current recipe instances
     * from the id-keyed cache so the rule is never lost.
     */
    @Inject(
            method = "replaceRecipes(Ljava/lang/Iterable;)V",
            at = @At("RETURN"),
            remap = false
    )
    private void mekatier$restampTiers(Iterable<RecipeHolder<?>> recipes, CallbackInfo ci) {
        RecipeTierCache.stampAll(recipes);
    }
}
