package com.mekatier.net;

import com.mekatier.MekatierMod;
import com.mekatier.api.RecipeTiers;
import com.mekatier.api.TierRule;
import com.mekatier.client.ClientPressureEffectSync;
import com.mekatier.client.ClientTierSync;
import com.mekatier.core.PressureUpgradeEffects;
import com.mekatier.core.PressureUpgradeKind;
import com.mekatier.core.PressureUpgradeTypes;
import com.mekatier.core.RecipeTierCache;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Network plumbing for the client side tier information (used by the JEI overlay and the pressure
 * upgrade tooltips).
 */
public final class MekatierNetwork {
    private MekatierNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToClient(
                        TierSyncPayload.TYPE,
                        TierSyncPayload.STREAM_CODEC,
                        (payload, context) -> context.enqueueWork(() -> ClientTierSync.apply(payload.rules()))
                )
                .playToClient(
                        PressureEffectSyncPayload.TYPE,
                        PressureEffectSyncPayload.STREAM_CODEC,
                        (payload, context) -> context.enqueueWork(() -> ClientPressureEffectSync.apply(payload.effects()))
                );
    }

    /**
     * NeoForge fires this for a single player on login and for all players after a datapack reload, right
     * before the (re)sync of recipes. We send the rule map and the pressure upgrade effect map here so the
     * client has them ready.
     */
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        Map<ResourceLocation, TierRule> rules = collectRules(server.getRecipeManager());
        TierSyncPayload payload = new TierSyncPayload(rules);
        Map<String, PressureUpgradeEffects.Effect> effects = collectEffects();
        PressureEffectSyncPayload effectPayload = new PressureEffectSyncPayload(effects);
        event.getRelevantPlayers().forEach(player -> {
            PacketDistributor.sendToPlayer(player, payload);
            PacketDistributor.sendToPlayer(player, effectPayload);
        });
        MekatierMod.LOGGER.info("Syncing {} recipe tier rule(s) and {} pressure upgrade effect(s) to clients",
                rules.size(), effects.size());
    }

    private static Map<String, PressureUpgradeEffects.Effect> collectEffects() {
        Map<String, PressureUpgradeEffects.Effect> effects = new HashMap<>();
        for (Map.Entry<PressureUpgradeKind, PressureUpgradeEffects.Effect> entry : PressureUpgradeEffects.snapshotAll().entrySet()) {
            effects.put(entry.getKey().dataKey(), entry.getValue());
        }
        return effects;
    }

    public static Map<ResourceLocation, TierRule> collectRules(RecipeManager manager) {
        Map<ResourceLocation, TierRule> rules = new HashMap<>();
        for (RecipeHolder<?> holder : manager.getRecipes()) {
            // Recipes without tier information fall back to RecipeTiers.defaultRule() on both sides, so only
            // rules that differ from it need to be sent (e.g. an explicit "mekanism:none" = "普通" rule while
            // Mekanism Steam Era is loaded, where the default is the steam tier).
            TierRule rule = RecipeTierCache.get(holder.id());
            if (!RecipeTiers.isDefaultRule(rule)) {
                rules.put(holder.id(), rule);
            }
        }
        return rules;
    }
}
