package com.mekatier;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Startup configuration for the mod.
 *
 * <p>It is registered as a {@link net.neoforged.fml.config.ModConfig.Type#STARTUP} config because
 * {@code register}, {@code fineGrained} and {@code registerGeneric} decide which items and which
 * {@code Upgrade} enum constants exist, and registry entries are frozen long before common/server configs
 * are loaded. The file lives at {@code config/mekatier-startup.toml}; changing those options requires a
 * game restart.
 *
 * <p>Every value carries a translation key ({@code mekatier.configuration.*}) so in-game config editors
 * (NeoForge's built-in configuration screen, Configured and Another Config Manager) show localized names
 * and tooltips instead of raw TOML paths. The registration switches are marked as requiring a game
 * restart; the multiplier/limit values are read whenever an upgrade is evaluated (and can additionally
 * be overridden per tier by a data pack, see {@code PressureUpgradeEffects}).
 */
public final class MekatierConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue REGISTER_PRESSURE_UPGRADE;
    public static final ModConfigSpec.BooleanValue FINE_GRAINED_PRESSURE_UPGRADES;
    public static final ModConfigSpec.BooleanValue REGISTER_GENERIC_PRESSURE_UPGRADE;
    public static final ModConfigSpec.DoubleValue PRESSURE_SPEED_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue PRESSURE_ENERGY_MULTIPLIER;
    public static final ModConfigSpec.IntValue PRESSURE_MAX_PER_MACHINE;
    public static final ModConfigSpec.IntValue PRESSURE_MAX_TIER_JUMP;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.translation("mekatier.configuration.pressureUpgrade");
        builder.push("pressureUpgrade");
        REGISTER_PRESSURE_UPGRADE = builder
                .translation("mekatier.configuration.pressureUpgrade.register")
                .comment("Whether the pressure upgrade (and its variants) is registered at all.",
                        "When false no item is registered and existing pressure upgrades stop working. Requires a restart.")
                .gameRestart()
                .define("register", true);
        FINE_GRAINED_PRESSURE_UPGRADES = builder
                .translation("mekatier.configuration.pressureUpgrade.fineGrained")
                .comment("Fine-grained pressure upgrade management (default true).",
                        "When true every factory tier has its own pressure upgrade, which can only be installed on",
                        "factories of that tier and crosses to the next tier. maxTierJump and the per-copy jump rules",
                        "only apply when this is false. Requires a restart.")
                .gameRestart()
                .define("fineGrained", true);
        REGISTER_GENERIC_PRESSURE_UPGRADE = builder
                .translation("mekatier.configuration.pressureUpgrade.registerGeneric")
                .comment("Whether the level-less generic pressure upgrade item is also registered while fine-grained",
                        "management is enabled (default false). Only takes effect when fineGrained is true.",
                        "Requires a restart.")
                .gameRestart()
                .define("registerGeneric", false);
        PRESSURE_SPEED_MULTIPLIER = builder
                .translation("mekatier.configuration.pressureUpgrade.speedMultiplier")
                .comment("Default processing speed multiplier while a pressure upgrade is installed (0.1 - 10.0).",
                        "Values above 1.0 make the machine faster, values below 1.0 slower. 1.0 keeps vanilla speed.",
                        "Can be overridden per upgrade variant with a data pack (data/<namespace>/mekatier/pressure_upgrades.json).")
                .defineInRange("speedMultiplier", 1.0D, 0.1D, 10.0D);
        PRESSURE_ENERGY_MULTIPLIER = builder
                .translation("mekatier.configuration.pressureUpgrade.energyMultiplier")
                .comment("Default energy consumption multiplier while a pressure upgrade is installed (0.1 - 10.0).",
                        "1.0 keeps vanilla energy usage. Can be overridden per upgrade variant with a data pack.")
                .defineInRange("energyMultiplier", 1.0D, 0.1D, 10.0D);
        PRESSURE_MAX_PER_MACHINE = builder
                .translation("mekatier.configuration.pressureUpgrade.maxPerMachine")
                .comment("Default maximum number of pressure upgrades that can be installed in a single machine (1 - 64).",
                        "Can be overridden per upgrade variant with a data pack (max_install).")
                .defineInRange("maxPerMachine", 1, 1, 64);
        PRESSURE_MAX_TIER_JUMP = builder
                .translation("mekatier.configuration.pressureUpgrade.maxTierJump")
                .comment("Maximum number of extra recipe tiers a machine may reach through pressure upgrades (1 - 12).",
                        "Only takes effect when fineGrained is disabled (or when the generic upgrade is used):",
                        "for example 1 lets an ultimate machine run overclocked (EMek variant) or absolute (MekE variant) recipes.")
                .defineInRange("maxTierJump", 1, 1, 12);
        builder.pop();
        SPEC = builder.build();
    }

    private MekatierConfig() {
    }

    public static boolean registerPressureUpgrade() {
        // The Upgrade enum extension runs during class initialization and may happen before the config
        // is loaded; fall back to the default (enabled) in that case.
        try {
            return REGISTER_PRESSURE_UPGRADE.get();
        } catch (IllegalStateException notLoadedYet) {
            return true;
        }
    }

    public static boolean fineGrainedPressureUpgrades() {
        // Same reasoning as registerPressureUpgrade(): the default (enabled) is used if Upgrade
        // initializes before the STARTUP config has been loaded.
        try {
            return FINE_GRAINED_PRESSURE_UPGRADES.get();
        } catch (IllegalStateException notLoadedYet) {
            return true;
        }
    }

    public static boolean registerGenericPressureUpgrade() {
        try {
            return REGISTER_GENERIC_PRESSURE_UPGRADE.get();
        } catch (IllegalStateException notLoadedYet) {
            return false;
        }
    }

    public static double pressureSpeedMultiplier() {
        return PRESSURE_SPEED_MULTIPLIER.get();
    }

    public static double pressureEnergyMultiplier() {
        return PRESSURE_ENERGY_MULTIPLIER.get();
    }

    public static int pressureMaxPerMachine() {
        return PRESSURE_MAX_PER_MACHINE.get();
    }

    public static int pressureMaxTierJump() {
        return PRESSURE_MAX_TIER_JUMP.get();
    }
}
