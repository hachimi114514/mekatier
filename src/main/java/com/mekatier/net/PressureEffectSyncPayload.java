package com.mekatier.net;

import com.mekatier.MekatierMod;
import com.mekatier.core.PressureUpgradeEffects;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Sent from the server to every client whenever datapacks are (re)synced: the effective per-variant
 * {@link PressureUpgradeEffects.Effect} values (after applying data pack overrides on top of the
 * server's config defaults). The client uses them for item tooltips and JEI so it shows exactly what
 * the server enforces.
 */
public record PressureEffectSyncPayload(Map<String, PressureUpgradeEffects.Effect> effects)
        implements CustomPacketPayload {
    public static final Type<PressureEffectSyncPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MekatierMod.MODID, "pressure_effect_sync")
    );

    public static final StreamCodec<ByteBuf, PressureUpgradeEffects.Effect> EFFECT_CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, PressureUpgradeEffects.Effect::speed,
            ByteBufCodecs.DOUBLE, PressureUpgradeEffects.Effect::energy,
            ByteBufCodecs.VAR_INT, PressureUpgradeEffects.Effect::tierJump,
            ByteBufCodecs.VAR_INT, PressureUpgradeEffects.Effect::maxInstall,
            PressureUpgradeEffects.Effect::new
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, PressureEffectSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.<ByteBuf, String, PressureUpgradeEffects.Effect, Map<String, PressureUpgradeEffects.Effect>>map(
                    HashMap::new, ByteBufCodecs.STRING_UTF8, EFFECT_CODEC
            ),
            PressureEffectSyncPayload::effects,
            PressureEffectSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
