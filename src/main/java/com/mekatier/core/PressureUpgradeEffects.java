package com.mekatier.core;

import com.mekatier.MekatierConfig;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

/**
 * Effective parameters of a pressure upgrade: how much it speeds up / costs the machine, how many
 * tiers one upgrade unlocks and how many copies a machine may hold.
 *
 * <p>Defaults come from the STARTUP config ({@code speedMultiplier}, {@code energyMultiplier},
 * {@code maxPerMachine} and {@code tier_jump = 1}). Data packs can override any of these values per
 * upgrade variant through {@code data/<namespace>/mekatier/pressure_upgrades.json}:
 *
 * <pre>{@code
 * {
 *   "basic":              { "speed": 1.5, "energy": 2.0, "tier_jump": 1, "max_install": 4 },
 *   "ultimate_overclocked": { "speed": 2.0, "energy": 3.0 }
 * }
 * }</pre>
 *
 * <p>Keys are {@link PressureUpgradeKind#dataKey()} (basic, advanced, elite, ultimate_overclocked,
 * ultimate_absolute, absolute, supreme, cosmic, overclocked, quantum, dense, multiversal, generic).
 * All fields are optional; unknown keys and invalid values are logged and ignored. The server sends the
 * resolved values to clients on datapack sync, so tooltips show what the server actually uses.
 */
public final class PressureUpgradeEffects {
    public static final String DATA_DIRECTORY = "mekatier";
    public static final String DATA_FILE = "pressure_upgrades.json";
    public static final String DATA_PATH = DATA_DIRECTORY + "/" + DATA_FILE;

    public static final double MIN_MULTIPLIER = 0.01D;
    public static final double MAX_MULTIPLIER = 100.0D;
    public static final int MIN_TIER_JUMP = 1;
    public static final int MAX_TIER_JUMP = 12;
    public static final int MIN_INSTALL = 1;
    public static final int MAX_INSTALL = 64;

    /** Immutable per-upgrade parameters. Invalid values are clamped by the compact constructor. */
    public record Effect(double speed, double energy, int tierJump, int maxInstall) {
        public Effect {
            speed = clampMultiplier(speed);
            energy = clampMultiplier(energy);
            tierJump = Math.max(MIN_TIER_JUMP, Math.min(MAX_TIER_JUMP, tierJump));
            maxInstall = Math.max(MIN_INSTALL, Math.min(MAX_INSTALL, maxInstall));
        }
    }

    private static volatile Map<PressureUpgradeKind, Effect> overrides = Map.of();

    private PressureUpgradeEffects() {
    }

    /** @return the value clamped to the supported multiplier range. */
    public static double clampMultiplier(double value) {
        if (!Double.isFinite(value)) {
            return 1.0D;
        }
        return Math.max(MIN_MULTIPLIER, Math.min(MAX_MULTIPLIER, value));
    }

    /** @return the parameters used when no data pack overrides a variant. */
    public static Effect defaults() {
        double speed = 1.0D;
        double energy = 1.0D;
        int max = 1;
        try {
            speed = MekatierConfig.pressureSpeedMultiplier();
            energy = MekatierConfig.pressureEnergyMultiplier();
            max = MekatierConfig.pressureMaxPerMachine();
        } catch (IllegalStateException notLoadedYet) {
            // Config not loaded yet (e.g. while building the main menu): keep the built-in defaults.
        }
        return new Effect(speed, energy, 1, max);
    }

    /** @return the effective parameters of a variant (data pack override, otherwise config defaults). */
    public static Effect get(@Nullable PressureUpgradeKind kind) {
        if (kind == null) {
            return defaults();
        }
        Effect effect = overrides.get(kind);
        return effect != null ? effect : defaults();
    }

    /** Replaces all overrides (data pack reload on the server, or the sync payload on the client). */
    public static void replaceAll(Map<PressureUpgradeKind, Effect> effects) {
        overrides = effects.isEmpty() ? Map.of() : Map.copyOf(effects);
    }

    /** @return effective parameters for every registered variant, used for syncing to clients. */
    public static Map<PressureUpgradeKind, Effect> snapshotAll() {
        List<PressureUpgradeKind> kinds = PressureUpgradeTypes.registeredKinds();
        if (kinds.isEmpty()) {
            kinds = PressureUpgradeTypes.activeKinds();
        }
        Map<PressureUpgradeKind, Effect> snapshot = new EnumMap<>(PressureUpgradeKind.class);
        for (PressureUpgradeKind kind : kinds) {
            snapshot.put(kind, get(kind));
        }
        return snapshot;
    }
}
