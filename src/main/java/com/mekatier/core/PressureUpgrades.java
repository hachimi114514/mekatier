package com.mekatier.core;

import com.mekatier.MekatierConfig;
import com.mekatier.api.RecipeTiers;
import com.mekatier.api.TierId;
import com.mekatier.item.ItemPressureUpgrade;
import com.mekatier.registry.MekatierRegistry;
import java.util.List;
import mekanism.api.Upgrade;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.component.TileComponentUpgrade;
import mekanism.common.tile.interfaces.IUpgradeTile;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

/**
 * Runtime helpers for the pressure upgrade: which machines may install it, how many tiers it grants
 * and how it scales speed and energy.
 *
 * <p>The installed state lives in Mekanism's own upgrade map (see {@link PressureUpgradeTypes}); this
 * class only reads that map and applies the mod's rules on top of it.
 *
 * <p>Two modes exist, chosen once at startup by {@code pressureUpgrade.fineGrained}:
 * <ul>
 *     <li><b>Fine-grained</b> ({@link #isFineGrained()}): every variant is tied to a factory tier and may
 *     only be installed on that tier (plus both families on Evolved Mekanism Extras hybrids); it unlocks
 *     the variant's target tier(s) defined by {@link PressureUpgradeKind} and the data pack
 *     {@code tier_jump}. {@code maxTierJump} is ignored.</li>
 *     <li><b>Legacy</b>: one or two universal variants, installable on any tiered machine, boosting by
 *     {@code min(installed, maxTierJump)} tiers within the machine's family (the ultimate variants cross
 *     into the EMek / MekE family).</li>
 * </ul>
 */
public final class PressureUpgrades {
    /** Mod id of Evolved Mekanism (the "EMek" family: overclocked..creative). */
    public static final String EVOLVED_MODID = "evolvedmekanism";
    /** Mod id of Mekanism Extras (the "MekE" family: absolute..infinite). */
    public static final String EXTRAS_MODID = "mekanism_extras";
    /** Mod id of Mekanism Steam Era (the steam tier below "无需", which is shown as "普通" when it is loaded). */
    public static final String STEAM_ERA_MODID = "mekanism_steam_era";

    private PressureUpgrades() {
    }

    /** @return true when fine-grained management was active when the upgrade constants were created. */
    public static boolean isFineGrained() {
        return PressureUpgradeTypes.fineMode();
    }

    /** @return true when Mekanism Steam Era is loaded (default recipes are then steam tier, "无需" is "普通"). */
    public static boolean steamEraLoaded() {
        return isModLoaded(STEAM_ERA_MODID);
    }

    /** @return true when the given mod id is currently loaded; never throws outside a normal game launch. */
    public static boolean isModLoaded(String modId) {
        try {
            ModList modList = ModList.get();
            return modList != null && modList.isLoaded(modId);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** @return the upgrade component of the machine behind {@code handler}, or {@code null}. */
    @Nullable
    private static TileComponentUpgrade componentOf(Object handler) {
        if (handler instanceof IUpgradeTile upgradeTile) {
            return upgradeTile.getComponent();
        }
        return null;
    }

    /** @return how many pressure upgrades are installed in the machine behind {@code handler}. */
    public static int installedCount(Object handler) {
        if (!MekatierConfig.registerPressureUpgrade()) {
            return 0;
        }
        TileComponentUpgrade component = componentOf(handler);
        if (component == null) {
            return 0;
        }
        int total = 0;
        for (Upgrade upgrade : PressureUpgradeTypes.all()) {
            total += Math.max(0, component.getUpgrades(upgrade));
        }
        return total;
    }

    /** @return how many copies of one specific pressure upgrade variant are installed in the machine. */
    public static int installedCount(Object handler, PressureUpgradeKind kind) {
        TileComponentUpgrade component = componentOf(handler);
        Upgrade upgrade = PressureUpgradeTypes.upgradeFor(kind);
        if (component == null || upgrade == null) {
            return 0;
        }
        return Math.max(0, component.getUpgrades(upgrade));
    }

    /** @return the variant installed in the machine behind {@code handler} (quietly falls back to generic). */
    public static PressureUpgradeKind installedKind(Object handler) {
        PressureUpgradeKind kind = installedKindOrNull(handler);
        return kind == null ? PressureUpgradeKind.GENERIC : kind;
    }

    /** @return the variant installed in the machine behind {@code handler}, or {@code null} when none. */
    @Nullable
    public static PressureUpgradeKind installedKindOrNull(Object handler) {
        TileComponentUpgrade component = componentOf(handler);
        if (component != null) {
            for (Upgrade upgrade : PressureUpgradeTypes.all()) {
                if (component.getUpgrades(upgrade) > 0) {
                    PressureUpgradeKind kind = PressureUpgradeTypes.kindOf(upgrade);
                    if (kind != null) {
                        return kind;
                    }
                }
            }
        }
        return null;
    }

    /** @return effective parameters (speed, energy, tier jump, max install) of a variant. */
    public static PressureUpgradeEffects.Effect effect(PressureUpgradeKind kind) {
        return PressureUpgradeEffects.get(kind);
    }

    /** @return the maximum number of copies of this variant a machine may hold. */
    public static int maxInstall(@Nullable PressureUpgradeKind kind) {
        return Math.max(1, Math.min(64, PressureUpgradeEffects.get(kind).maxInstall()));
    }

    /** @return how many tiers an installed count may raise the machine (legacy / generic path). */
    public static int jumpLevels(int installedCount) {
        if (installedCount <= 0) {
            return 0;
        }
        return Math.min(installedCount, Math.max(1, MekatierConfig.pressureMaxTierJump()));
    }

    /** @return the speed multiplier of the installed pressure upgrade, otherwise {@code 1.0}. */
    public static double speedMultiplier(Object handler) {
        if (installedCount(handler) <= 0) {
            return 1.0D;
        }
        return PressureUpgradeEffects.get(installedKind(handler)).speed();
    }

    /** @return the energy multiplier of the installed pressure upgrade, otherwise {@code 1.0}. */
    public static double energyMultiplier(Object handler) {
        if (installedCount(handler) <= 0) {
            return 1.0D;
        }
        return PressureUpgradeEffects.get(installedKind(handler)).energy();
    }

    /** @return the extra level mask granted by a per-tier variant (0 for the generic variant). */
    public static int grantedMask(PressureUpgradeKind kind) {
        if (!kind.isPerTier()) {
            return 0;
        }
        return kind.grantedMask(PressureUpgradeEffects.get(kind).tierJump());
    }

    /** @return whether this variant may cross from {@code ultimate} into the Evolved Mekanism family. */
    public static boolean allowsEvolved(PressureUpgradeKind kind) {
        return kind.family() == PressureUpgradeKind.Family.EVOLVED
                || (kind == PressureUpgradeKind.GENERIC && isModLoaded(EVOLVED_MODID));
    }

    /** @return whether this variant may cross from {@code ultimate} into the Mekanism Extras family. */
    public static boolean allowsExtras(PressureUpgradeKind kind) {
        return kind.family() == PressureUpgradeKind.Family.EXTRAS
                || (kind == PressureUpgradeKind.GENERIC && isModLoaded(EXTRAS_MODID));
    }

    /** Why a pressure upgrade may or may not be installed into a machine. */
    public enum InstallResult {
        /** The machine can take another pressure upgrade of this variant. */
        SUCCESS,
        /** The pressure upgrade is disabled in the config. */
        DISABLED,
        /** The machine has no factory tier (smelter, enrichment chamber, ...). */
        NOT_TIERED,
        /** The machine cannot hold upgrades (or its upgrade component is missing). */
        NOT_INSTALLABLE,
        /** The machine already holds the maximum number of pressure upgrades of this variant. */
        FULL,
        /** The machine already holds a pressure upgrade of a different variant. */
        WRONG_VARIANT,
        /** Fine-grained mode: the machine's factory tier does not match the upgrade's tier. */
        WRONG_TIER
    }

    /**
     * @return why a pressure upgrade of the given variant may (not) be installed into a machine; see
     *         {@link InstallResult}.
     */
    public static InstallResult installReason(@Nullable TileEntityMekanism tile, @Nullable PressureUpgradeKind kind) {
        if (kind == null || !MekatierConfig.registerPressureUpgrade()) {
            return InstallResult.DISABLED;
        }
        if (tile == null || !tile.supportsUpgrades()) {
            return InstallResult.NOT_INSTALLABLE;
        }
        // Machines without a factory tier (smelters, enrichment chambers, ...) are not allowed to install it.
        if (!TierContext.isTieredMachine(tile)) {
            return InstallResult.NOT_TIERED;
        }
        TileComponentUpgrade component = tile.getComponent();
        if (component == null || PressureUpgradeTypes.upgradeFor(kind) == null) {
            return InstallResult.NOT_INSTALLABLE;
        }
        if (isFineGrained() && kind.isPerTier()) {
            // Only factories of the upgrade's own tier (or a hybrid covering it) may take this variant.
            if ((TierContext.baseMachineMaskOf(tile) & kind.sourceMask()) == 0) {
                return InstallResult.WRONG_TIER;
            }
        }
        int same = 0;
        int other = 0;
        for (Upgrade upgrade : PressureUpgradeTypes.all()) {
            int count = Math.max(0, component.getUpgrades(upgrade));
            if (count == 0) {
                continue;
            }
            if (PressureUpgradeTypes.kindOf(upgrade) == kind) {
                same += count;
            } else {
                other += count;
            }
        }
        // One machine only holds one variant at a time (different tiers or families cannot be mixed).
        if (other > 0) {
            return InstallResult.WRONG_VARIANT;
        }
        if (same >= maxInstall(kind)) {
            return InstallResult.FULL;
        }
        return InstallResult.SUCCESS;
    }

    /** @return true when a pressure upgrade of the given variant may be installed into the machine. */
    public static boolean canInstall(@Nullable TileEntityMekanism tile, @Nullable PressureUpgradeKind kind) {
        return installReason(tile, kind) == InstallResult.SUCCESS;
    }

    /** @return true when the given upgrade slot (owned by some machine) may accept the upgrade item. */
    public static boolean canInstall(@Nullable PressureUpgradeSlot slot, PressureUpgradeKind kind) {
        return slot != null && canInstall(slot.mekatier$getTile(), kind);
    }

    /** @return the red action bar text explaining why an installation failed, or {@code null} on success. */
    @Nullable
    public static Component failureMessage(InstallResult result, @Nullable PressureUpgradeKind kind) {
        String key = switch (result) {
            case DISABLED -> "message.mekatier.pressure_upgrade.disabled";
            case NOT_TIERED -> "message.mekatier.pressure_upgrade.not_tiered";
            case NOT_INSTALLABLE -> "message.mekatier.pressure_upgrade.not_installable";
            case FULL -> "message.mekatier.pressure_upgrade.full";
            case WRONG_VARIANT -> "message.mekatier.pressure_upgrade.wrong_variant";
            case WRONG_TIER -> "message.mekatier.pressure_upgrade.wrong_tier";
            case SUCCESS -> null;
        };
        if (key == null) {
            return null;
        }
        if (result == InstallResult.FULL) {
            return Component.translatable(key, maxInstall(kind)).withStyle(ChatFormatting.RED);
        }
        if (result == InstallResult.WRONG_TIER && kind != null && kind.isPerTier()) {
            return Component.translatable(key, tierName(kind.sourceLevel())).withStyle(ChatFormatting.RED);
        }
        return Component.translatable(key).withStyle(ChatFormatting.RED);
    }

    /**
     * @return the localized display name of a machine/factory level. The "none" level is shown as "普通"
     *         (tier name) while Mekanism Steam Era is loaded, and as "plain machine" otherwise.
     */
    public static Component tierName(int level) {
        if (level == RecipeTiers.STEAM) {
            return Component.translatable("mekatier.tier." + RecipeTiers.idOf(level).translationKey());
        }
        if (level <= RecipeTiers.NONE) {
            if (level == RecipeTiers.NONE && steamEraLoaded()) {
                return Component.translatable("mekatier.tier.mekanism.normal");
            }
            return Component.translatable("mekatier.machine.plain");
        }
        TierId id = RecipeTiers.idOf(level);
        return Component.translatable("mekatier.tier." + id.translationKey());
    }

    /** Tells everyone currently looking at the machine that a pressure upgrade was installed. */
    public static void notifyInstalled(TileEntityMekanism tile) {
        if (tile.playersUsing.isEmpty()) {
            return;
        }
        int count = installedCount(tile);
        Component message = Component.translatable("message.mekatier.pressure_upgrade.installed", count);
        for (Player player : List.copyOf(tile.playersUsing)) {
            player.displayClientMessage(message, true);
        }
    }

    /** @return the item for a variant, or {@code null} when no pressure upgrade item is registered. */
    @Nullable
    public static Item itemFor(PressureUpgradeKind kind) {
        return MekatierRegistry.pressureUpgradeItem(kind);
    }

    /** @return the item representing one of our upgrade enum constants, or {@code null} for other upgrades. */
    @Nullable
    public static Item itemForUpgrade(@Nullable Upgrade upgrade) {
        PressureUpgradeKind kind = PressureUpgradeTypes.kindOf(upgrade);
        return kind == null ? null : itemFor(kind);
    }

    /** @return true when the stack is our pressure upgrade item. */
    public static boolean isPressureUpgrade(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof ItemPressureUpgrade;
    }
}
