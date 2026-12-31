package com.mekatier.registry;

import com.mekatier.MekatierConfig;
import com.mekatier.MekatierMod;
import com.mekatier.core.PressureUpgradeKind;
import com.mekatier.core.PressureUpgradeTypes;
import com.mekatier.item.ItemPressureUpgrade;
import java.util.EnumMap;
import java.util.Map;
import mekanism.api.Upgrade;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/**
 * Item and creative tab registrations.
 *
 * <p>Pressure upgrade items are registered for exactly the variants that {@code UpgradeEnumMixin}
 * appended to Mekanism's {@code Upgrade} enum (see {@link PressureUpgradeTypes#registeredKinds()}):
 * <ul>
 *     <li>fine-grained mode: one item per applicable factory tier ({@code pressurize_upgrade_basic},
 *     ...), plus the generic {@code pressurize_upgrade} when {@code registerGeneric} is enabled;</li>
 *     <li>legacy mode: the two ultimate variants when both add-ons are loaded, otherwise the generic
 *     {@code pressurize_upgrade}.</li>
 * </ul>
 * All events also go into a dedicated creative tab ({@code mekatier:pressure_upgrades}).
 */
public final class MekatierRegistry {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MekatierMod.MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MekatierMod.MODID);

    private static final Map<PressureUpgradeKind, DeferredItem<ItemPressureUpgrade>> PRESSURE_ITEMS =
            new EnumMap<>(PressureUpgradeKind.class);

    @Nullable
    public static DeferredHolder<CreativeModeTab, CreativeModeTab> PRESSURE_TAB;

    private MekatierRegistry() {
    }

    public static void register(IEventBus modBus) {
        // Make sure the enum constants added by UpgradeEnumMixin (and the registration snapshot) exist.
        PressureUpgradeTypes.ensureInitialized();
        if (MekatierConfig.registerPressureUpgrade()) {
            for (PressureUpgradeKind kind : PressureUpgradeTypes.registeredKinds()) {
                Upgrade upgrade = PressureUpgradeTypes.upgradeFor(kind);
                if (upgrade == null) {
                    continue;
                }
                DeferredItem<ItemPressureUpgrade> holder = ITEMS.register(kind.itemPath(),
                        () -> new ItemPressureUpgrade(kind, upgrade));
                PRESSURE_ITEMS.put(kind, holder);
            }
            PRESSURE_TAB = CREATIVE_TABS.register("pressure_upgrades", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.mekatier.pressure_upgrades"))
                    .icon(MekatierRegistry::iconStack)
                    .build());
        }
        ITEMS.register(modBus);
        CREATIVE_TABS.register(modBus);
        modBus.addListener(MekatierRegistry::addCreative);
    }

    /** @return the registered item for a variant, or {@code null} when that variant is not registered. */
    @Nullable
    public static Item pressureUpgradeItem(@Nullable PressureUpgradeKind kind) {
        if (kind == null) {
            return null;
        }
        DeferredItem<ItemPressureUpgrade> holder = PRESSURE_ITEMS.get(kind);
        return holder != null && holder.isBound() ? holder.get() : null;
    }

    private static ItemStack iconStack() {
        for (PressureUpgradeKind kind : PressureUpgradeKind.values()) {
            Item item = pressureUpgradeItem(kind);
            if (item != null) {
                return new ItemStack(item);
            }
        }
        return ItemStack.EMPTY;
    }

    private static void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (PRESSURE_TAB == null || !event.getTabKey().equals(PRESSURE_TAB.getKey())) {
            return;
        }
        for (DeferredItem<ItemPressureUpgrade> holder : PRESSURE_ITEMS.values()) {
            if (holder.isBound()) {
                event.accept(holder.get());
            }
        }
    }
}
