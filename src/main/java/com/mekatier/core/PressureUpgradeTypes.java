package com.mekatier.core;

import com.mekatier.MekatierConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import mekanism.api.Upgrade;
import org.jetbrains.annotations.Nullable;

/**
 * Holds the {@code mekanism.api.Upgrade} constants that {@code UpgradeEnumMixin} appends to Mekanism's
 * upgrade enum while {@code Upgrade.<clinit>} runs (the same extension mechanism Mekanism Extras uses
 * for its own extra upgrades).
 *
 * <p>Because the constants are real {@code Upgrade} enum entries, everything that already works for
 * vanilla upgrades works for the pressure upgrades too: the {@code EnumMap} on
 * {@code TileComponentUpgrade}, the vanilla upgrade window, the vanilla upgrade slot / install tick,
 * JEI-like tooltips such as MekaJadeUpgrades, and NBT serialization.
 *
 * <p>The set of appended constants is frozen once, when {@code Upgrade.<clinit>} runs (see
 * {@link #setRegistrationSnapshot}): fine-grained mode appends one upgrade per factory level, while the
 * legacy mode appends either the two ultimate variants (both add-ons installed) or the single generic
 * one. Because the registration snapshot is captured there, the rest of the mod reads
 * {@link #fineMode()} / {@link #registeredKinds()} instead of the live config so the item registry and
 * the upgrade behaviour always agree with the constants that actually exist.
 *
 * <p>This class must never touch a static member of {@code Upgrade} (other than through the arguments
 * handed to it) so that it can be used safely from inside {@code Upgrade}'s own class initializer.
 */
public final class PressureUpgradeTypes {
    private static final Map<PressureUpgradeKind, Upgrade> BY_KIND = new EnumMap<>(PressureUpgradeKind.class);
    private static final Map<Upgrade, PressureUpgradeKind> BY_UPGRADE = new IdentityHashMap<>();
    private static final List<Upgrade> ALL = new ArrayList<>();

    private static List<PressureUpgradeKind> registeredKinds = List.of();
    private static boolean fineMode = true;

    private PressureUpgradeTypes() {
    }

    /**
     * Forces {@code Upgrade} to initialize, which lets the enum extension mixin append the pressure
     * upgrade constants. Call this before reading {@link #all()} during mod loading.
     */
    public static void ensureInitialized() {
        Upgrade.values();
    }

    /**
     * Works out which pressure upgrade constants should exist in the current environment.
     * Called once by {@code UpgradeEnumMixin} while {@code Upgrade} is initialized.
     */
    public static List<PressureUpgradeKind> activeKinds() {
        boolean fine = MekatierConfig.fineGrainedPressureUpgrades();
        boolean generic = MekatierConfig.registerGenericPressureUpgrade();
        boolean evolved = PressureUpgrades.isModLoaded(PressureUpgrades.EVOLVED_MODID);
        boolean extras = PressureUpgrades.isModLoaded(PressureUpgrades.EXTRAS_MODID);
        boolean steam = PressureUpgrades.isModLoaded(PressureUpgrades.STEAM_ERA_MODID);
        List<PressureUpgradeKind> kinds = new ArrayList<>();
        for (PressureUpgradeKind kind : PressureUpgradeKind.values()) {
            boolean active = switch (kind) {
                case GENERIC -> fine ? generic : !(evolved && extras);
                case BASIC, ADVANCED, ELITE -> fine;
                case ULTIMATE_OVERCLOCKED -> evolved && (fine || extras);
                case ULTIMATE_ABSOLUTE -> extras && (fine || evolved);
                case OVERCLOCKED, QUANTUM, DENSE, MULTIVERSAL -> fine && evolved;
                case ABSOLUTE, SUPREME, COSMIC -> fine && extras;
                // The steam variant only exists while fine-grained management is on and Steam Era is
                // installed; in legacy mode steam machines simply take the generic upgrade.
                case STEAM -> fine && steam;
            };
            if (active) {
                kinds.add(kind);
            }
        }
        return kinds;
    }

    /** Called by {@code UpgradeEnumMixin} before it appends the constants. */
    public static void setRegistrationSnapshot(boolean fine, List<PressureUpgradeKind> kinds) {
        fineMode = fine;
        registeredKinds = List.copyOf(kinds);
    }

    /** Called by {@code UpgradeEnumMixin} once per appended enum constant. */
    public static void register(PressureUpgradeKind kind, Upgrade upgrade) {
        BY_KIND.put(kind, upgrade);
        BY_UPGRADE.put(upgrade, kind);
        ALL.add(upgrade);
    }

    /** @return all pressure upgrade constants that exist in this environment, in append order. */
    public static List<Upgrade> all() {
        return Collections.unmodifiableList(ALL);
    }

    /** @return the variants that were actually appended during {@code Upgrade.<clinit>}. */
    public static List<PressureUpgradeKind> registeredKinds() {
        return registeredKinds;
    }

    /** @return true when the fine-grained mode was active when the upgrade constants were created. */
    public static boolean fineMode() {
        return fineMode;
    }

    /** @return true when the given Mekanism upgrade constant is one of our pressure upgrades. */
    public static boolean isPressureUpgrade(@Nullable Upgrade upgrade) {
        return upgrade != null && BY_UPGRADE.containsKey(upgrade);
    }

    /** @return the variant represented by the given enum constant, or {@code null} when it is not ours. */
    @Nullable
    public static PressureUpgradeKind kindOf(@Nullable Upgrade upgrade) {
        return upgrade == null ? null : BY_UPGRADE.get(upgrade);
    }

    /** @return the enum constant for a variant, or {@code null} when that variant is not registered here. */
    @Nullable
    public static Upgrade upgradeFor(@Nullable PressureUpgradeKind kind) {
        return kind == null ? null : BY_KIND.get(kind);
    }
}
