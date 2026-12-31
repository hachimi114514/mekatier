package com.mekatier.client;

import com.mekatier.core.PressureUpgradeEffects;
import com.mekatier.core.PressureUpgradeKind;
import java.util.EnumMap;
import java.util.Map;

/**
 * Client-only payload handler for {@link com.mekatier.net.PressureEffectSyncPayload}. Only ever loaded
 * (and executed) on the client.
 */
public final class ClientPressureEffectSync {
    private ClientPressureEffectSync() {
    }

    public static void apply(Map<String, PressureUpgradeEffects.Effect> effects) {
        Map<PressureUpgradeKind, PressureUpgradeEffects.Effect> parsed = new EnumMap<>(PressureUpgradeKind.class);
        effects.forEach((key, effect) -> {
            PressureUpgradeKind kind = PressureUpgradeKind.byKey(key);
            if (kind != null && effect != null) {
                parsed.put(kind, effect);
            }
        });
        PressureUpgradeEffects.replaceAll(parsed);
    }
}
