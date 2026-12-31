package com.mekatier.mixin;

import com.mekatier.MekatierConfig;
import com.mekatier.core.PressureUpgradeKind;
import com.mekatier.core.PressureUpgradeTypes;
import com.mekatier.core.PressureUpgrades;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.function.IntFunction;
import mekanism.api.Upgrade;
import mekanism.api.text.EnumColor;
import mekanism.api.text.ILangEntry;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Appends the pressure upgrades as real constants of Mekanism's {@code Upgrade} enum, the same way
 * Mekanism Extras extends that enum for its own upgrades.
 *
 * <p>Doing so makes Mekanism treat the pressure upgrades like any other upgrade: they live in the
 * vanilla {@code EnumMap} of {@code TileComponentUpgrade} (so they are saved/loaded/synced and shown in
 * the upgrade window without custom code), and they are automatically picked up by
 * MekaJadeUpgrades' upgrade list.
 *
 * <p>Which constants exist is decided once by {@link PressureUpgradeTypes#activeKinds()}:
 * <ul>
 *     <li>fine-grained mode ({@code fineGrained = true}): one constant per applicable factory tier
 *     ({@code basic}..{@code elite}, plus the Evolved Mekanism and Mekanism Extras families when those
 *     add-ons are loaded), and optionally the generic one when {@code registerGeneric} is enabled;</li>
 *     <li>legacy mode ({@code fineGrained = false}): both add-ons loaded -> the ultimate overclocked and
 *     ultimate absolute variants; otherwise -> one generic {@code pressurize_upgrade}.</li>
 * </ul>
 * Adding constants requires re-creating the enum's {@code $VALUES} array and its lookup tables.
 */
@Mixin(value = Upgrade.class, remap = false)
public abstract class UpgradeEnumMixin {
    @Shadow
    @Final
    @Mutable
    private static Upgrade[] $VALUES;

    @Shadow
    @Final
    @Mutable
    public static Codec<Upgrade> CODEC;

    @Shadow
    @Final
    @Mutable
    public static IntFunction<Upgrade> BY_ID;

    @Shadow
    @Final
    @Mutable
    public static StreamCodec<ByteBuf, Upgrade> STREAM_CODEC;

    @Invoker("<init>")
    public static Upgrade mekatier$create(String enumName, int ordinal, String serializedName, ILangEntry langKey,
            ILangEntry descLangKey, int maxStack, EnumColor color) {
        throw new AssertionError();
    }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void mekatier$appendPressureUpgrades(CallbackInfo ci) {
        // The constants are appended regardless of the register config option so that saves created
        // with pressure upgrades keep resolving their ordinal after the option is switched off; the
        // option only controls whether the item exists / whether machines accept the upgrade.
        boolean fine = MekatierConfig.fineGrainedPressureUpgrades();
        List<PressureUpgradeKind> kinds = PressureUpgradeTypes.activeKinds();
        PressureUpgradeTypes.setRegistrationSnapshot(fine, kinds);
        Upgrade[] old = $VALUES;
        int baseOrdinal = old[old.length - 1].ordinal() + 1;
        Upgrade[] added = new Upgrade[kinds.size()];
        for (int i = 0; i < kinds.size(); i++) {
            PressureUpgradeKind kind = kinds.get(i);
            added[i] = mekatier$add(baseOrdinal + i, kind,
                    kind.upgradeLangKey(),
                    "tooltip.mekatier.pressurize_upgrade." + kind.dataKey(),
                    kind.color());
        }
        Upgrade[] merged = Arrays.copyOf(old, old.length + added.length);
        System.arraycopy(added, 0, merged, old.length, added.length);
        $VALUES = merged;
        mekatier$rebuildLookups(merged);
    }

    @Inject(method = "getMax", at = @At("HEAD"), cancellable = true)
    private void mekatier$pressureMax(CallbackInfoReturnable<Integer> cir) {
        PressureUpgradeKind kind = PressureUpgradeTypes.kindOf((Upgrade) (Object) this);
        if (kind != null) {
            // The per-variant limit (config maxPerMachine by default, overridable by a data pack's
            // max_install) also caps how many upgrades a single stack can install at once.
            cir.setReturnValue(PressureUpgrades.maxInstall(kind));
        }
    }

    private static Upgrade mekatier$add(int ordinal, PressureUpgradeKind kind, String nameKey, String descKey,
            EnumColor color) {
        ILangEntry langKey = () -> nameKey;
        ILangEntry descLangKey = () -> descKey;
        Upgrade upgrade = mekatier$create(kind.enumName(), ordinal, kind.serializedName(), langKey, descLangKey, 64, color);
        PressureUpgradeTypes.register(kind, upgrade);
        return upgrade;
    }

    private static void mekatier$rebuildLookups(Upgrade[] values) {
        Function<String, Upgrade> byName = StringRepresentable.createNameLookup(values, Function.identity());
        Function<String, Upgrade> byNameWithAlias = name -> "gas".equals(name) ? Upgrade.CHEMICAL : byName.apply(name);
        CODEC = new StringRepresentable.EnumCodec<>(values, byNameWithAlias);
        BY_ID = ByIdMap.continuous(Upgrade::ordinal, values, ByIdMap.OutOfBoundsStrategy.WRAP);
        STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Upgrade::ordinal);
    }
}
