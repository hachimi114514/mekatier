package com.mekatier.item;

import com.mekatier.MekatierConfig;
import com.mekatier.core.PressureUpgradeEffects;
import com.mekatier.core.PressureUpgradeKind;
import com.mekatier.core.PressureUpgrades;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import mekanism.api.Upgrade;
import mekanism.common.item.ItemUpgrade;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The pressure upgrade item. Its only behaviour lives on the machine (see {@link PressureUpgrades});
 * the item itself just carries its variant and shows a tooltip.
 */
public class ItemPressureUpgrade extends ItemUpgrade {
    private final PressureUpgradeKind kind;

    public ItemPressureUpgrade(PressureUpgradeKind kind, Upgrade upgrade) {
        super(upgrade, new Item.Properties());
        this.kind = kind;
    }

    public PressureUpgradeKind getKind() {
        return kind;
    }

    /**
     * Sneak + right-click on a machine installs the pressure upgrade directly, mirroring how Mekanism's own
     * upgrade items behave ({@code ItemUpgrade.useOn}). Non-sneaking right-clicks fall through so the
     * machine GUI still opens.
     */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        BlockEntity blockEntity = level.getBlockEntity(context.getClickedPos());
        if (!(blockEntity instanceof TileEntityMekanism tile) || !tile.supportsUpgrades()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        PressureUpgrades.InstallResult result = PressureUpgrades.installReason(tile, kind);
        if (result != PressureUpgrades.InstallResult.SUCCESS) {
            Component message = PressureUpgrades.failureMessage(result, kind);
            if (message != null) {
                player.displayClientMessage(message, true);
            }
            return InteractionResult.CONSUME;
        }
        // Vanilla's ItemUpgrade.useOn adds the upgrade (respecting Upgrade#getMax, which we route to
        // the variant's maxInstall) and shrinks the stack on the server side.
        return super.useOn(context);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        PressureUpgradeEffects.Effect effect = PressureUpgradeEffects.get(kind);
        if (kind.isPerTier() && PressureUpgrades.isFineGrained()) {
            // The steam variant is installed on steam machines, not on factories, so it gets its own wording.
            tooltip.add(Component.translatable(kind.isSteam()
                            ? "tooltip.mekatier.pressurize_upgrade.steam_source"
                            : "tooltip.mekatier.pressurize_upgrade.fine_source",
                    PressureUpgrades.tierName(kind.sourceLevel())).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.mekatier.pressurize_upgrade.fine_target",
                    grantedTargets(kind, effect.tierJump())).withStyle(ChatFormatting.GOLD));
        } else {
            tooltip.add(Component.translatable("tooltip.mekatier.pressurize_upgrade.desc",
                    MekatierConfig.pressureMaxTierJump()).withStyle(ChatFormatting.GRAY));
            String familyKey = switch (kind.family()) {
                case EVOLVED -> "tooltip.mekatier.pressurize_upgrade.evolved";
                case EXTRAS -> "tooltip.mekatier.pressurize_upgrade.extras";
                default -> "tooltip.mekatier.pressurize_upgrade.generic";
            };
            tooltip.add(Component.translatable(familyKey).withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable("tooltip.mekatier.pressurize_upgrade.speed",
                formatMultiplier(effect.speed())).withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable(kind.isSteam()
                        ? "tooltip.mekatier.pressurize_upgrade.steam_energy"
                        : "tooltip.mekatier.pressurize_upgrade.energy",
                formatMultiplier(effect.energy())).withStyle(ChatFormatting.RED));
        tooltip.add(Component.translatable("tooltip.mekatier.pressurize_upgrade.limit",
                PressureUpgrades.maxInstall(kind)).withStyle(ChatFormatting.GRAY));
    }

    /** @return the localized list of tier names unlocked by this variant (tier_jump may unlock several). */
    private static Component grantedTargets(PressureUpgradeKind kind, int tierJump) {
        MutableComponent result = Component.empty();
        int last = kind.lastGrantedLevel(tierJump);
        boolean first = true;
        for (int level = kind.targetLevel(); level <= last; level++) {
            if (!first) {
                result.append(Component.literal(" / "));
            }
            result.append(PressureUpgrades.tierName(level));
            first = false;
        }
        return result;
    }

    private static String formatMultiplier(double value) {
        DecimalFormat format = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT));
        return format.format(value);
    }
}
