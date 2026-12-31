package com.mekatier.net;

import com.mekatier.MekatierMod;
import com.mekatier.api.TierRule;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Sent from the server to every client whenever datapacks are (re)synced: maps recipe ids to their
 * {@link TierRule} (declared tier, allowed-level mask, auto-upgrade flag). Vanilla recipe synchronization only
 * carries the recipe codec data, so Mekanism's serializers drop our extra fields; this payload restores them
 * on the client for recipe viewers like JEI.
 */
public record TierSyncPayload(Map<ResourceLocation, TierRule> rules) implements CustomPacketPayload {
    public static final Type<TierSyncPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MekatierMod.MODID, "tier_sync")
    );

    public static final StreamCodec<ByteBuf, TierRule> RULE_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TierRule::requiredTier,
            ByteBufCodecs.VAR_INT, TierRule::allowedMask,
            ByteBufCodecs.BOOL, TierRule::autoUpgrade,
            ByteBufCodecs.STRING_UTF8, TierRule::namespace,
            TierRule::new
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, TierSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.<ByteBuf, ResourceLocation, TierRule, Map<ResourceLocation, TierRule>>map(
                    HashMap::new, ResourceLocation.STREAM_CODEC, RULE_CODEC
            ),
            TierSyncPayload::rules,
            TierSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
