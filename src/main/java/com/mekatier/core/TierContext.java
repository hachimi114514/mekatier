package com.mekatier.core;

import com.mekatier.api.RecipeTiers;
import java.lang.reflect.Field;
import java.util.ArrayDeque;
import mekanism.common.tile.factory.TileEntityFactory;
import net.minecraft.world.item.crafting.Recipe;

/**
 * Thread-local "which machine is currently looking up a recipe" context.
 *
 * <p>Mekanism's recipe caches are global per recipe type, so a lookup needs to know which machine is asking.
 * While a machine ticks (or sorts its inventory) we push its capability mask onto a small per-thread stack;
 * the cache lookups then skip recipes whose {@code requiredTier} is above what the machine can handle.
 *
 * <p>Machine capabilities are a bitmask of the levels the machine can act as ({@link RecipeTiers#bitOf(int)}):
 * <ul>
 *     <li>A plain (non factory) machine only covers {@link RecipeTiers#NONE}: ordinary recipes run on it
 *     (they are steam tier by default, or "无需" when Mekanism Steam Era is absent), never {@code basic}
 *     and above.</li>
 *     <li>A steam machine of the Mekanism Steam Era add-on only covers {@link RecipeTiers#STEAM}: ordinary
 *     recipes are steam tier by default so they run on it, while recipes that explicitly declare "无需"
 *     (shown as "普通" while the add-on is loaded) need a steam (or generic) pressure upgrade to reach
 *     {@link RecipeTiers#NONE}.</li>
 *     <li>A vanilla Mekanism factory covers its own level ({@code basic..ultimate}).</li>
 *     <li>Mekanism Extras factories cover their own level in {@code absolute..infinite}.</li>
 *     <li>Evolved Mekanism factories cover their own level in {@code overclocked..creative}.</li>
 *     <li>Evolved Mekanism Extras "advanced factories" are hybrids: they cover both add-on families at the
 *     same rank (absolute + overclocked, supreme + quantum, ...).</li>
 *     <li>MekMM (More Machine) factories, including the {@code mekaf} "advanced factories" that add factory
 *     versions of machines without a factory tier, use Mekanism's {@code FactoryTier} (vanilla 0..3, plus
 *     Evolved Mekanism's appended tiers 4..8 when that add-on is installed).</li>
 * </ul>
 * Every add-on family owns its own ordinals, so a Mekanism Extras machine never matches an Evolved Mekanism
 * recipe and vice versa. Outside of such a context ({@link #NO_CONTEXT}) everything is allowed, which keeps
 * recipe viewers, JEI/EMI, the client and any other API callers behaving exactly like vanilla Mekanism.
 *
 * <p>Factory machines with installed pressure upgrades ({@link PressureUpgrades}) additionally get the
 * tier(s) directly above their own level: normally the next tier inside the same family, and for ultimate
 * machines the first tier of the family selected by the upgrade variant (EMek -&gt; Evolved Mekanism,
 * MekE -&gt; Mekanism Extras). That is computed in {@link #machineMaskOf(Object)} on top of the base mask
 * returned by {@link #baseMachineMaskOf(Object)}.
 */
public final class TierContext {
    /** Marker for "no machine is asking, do not filter". */
    public static final int NO_CONTEXT = Integer.MIN_VALUE;
    /** Capability mask of machines that are not factories: only "无需" recipes are allowed. */
    public static final int PLAIN_MACHINE_MASK = RecipeTiers.bitOf(RecipeTiers.NONE);
    /** Capability mask of a bare steam machine: steam tier recipes (and default recipes while Steam Era is loaded). */
    public static final int STEAM_MACHINE_MASK = RecipeTiers.bitOf(RecipeTiers.STEAM);

    /**
     * Steam machine base class of the optional Mekanism Steam Era add-on (no compile time dependency:
     * recognised by class name).
     */
    private static final String STEAM_MACHINE_CLASS = "com.mekatier.steam.common.tile.TileEntitySteamMachineBase";
    /** Marker interface every steam machine implements (also recognised by name). */
    private static final String STEAM_MACHINE_INTERFACE = "com.mekatier.steam.api.ISteamMachine";

    /** Mekanism Extras factory tile: field {@code tier} is an {@code ExtraFactoryTier} (ordinal 0..3 -> absolute..infinite). */
    private static final String EXTRAS_FACTORY_CLASS = "com.jerry.mekextras.common.tile.factory.TileEntityExtraFactory";
    /**
     * Mekanism Extras' own {@code mekaf} advanced factories (washing/dissolving/crystallizing/... at
     * absolute..infinite): field {@code tier} is an {@code ExtraFactoryTier} as well.
     */
    private static final String EXTRAS_ADVANCED_FACTORY_CLASS =
            "com.jerry.mekextras.common.integration.mekaf.tile.factory.base.TileEntityExtraAdvancedFactoryBase";
    /**
     * Mekanism Extras' own {@code mekmm} factories (pressing/planting/replicating/... at
     * absolute..infinite): field {@code tier} is an {@code ExtraFactoryTier} as well.
     */
    private static final String EXTRAS_MORE_MACHINE_FACTORY_CLASS =
            "com.jerry.mekextras.common.integration.mekmm.tile.factory.TileEntityExtraMoreMachineFactory";
    /** Evolved Mekanism Extras factory base: field {@code tier} is an {@code EMExtraFactoryTier} (ordinal 0..3 -> both families at that rank). */
    private static final String EMEXTRAS_FACTORY_CLASS =
            "io.github.masyumero.emextras.common.integration.mekaf.tile.factory.base.TileEntityEMExtraAdvancedFactoryBase";
    /** MekMM (More Machine) factory base: field {@code tier} is a Mekanism {@code FactoryTier}. */
    private static final String MEKMM_FACTORY_CLASS = "com.jerry.mekmm.common.tile.factory.TileEntityMoreMachineFactory";
    /**
     * MekMM's {@code mekaf} "advanced factory" base (factory versions of machines that normally have no
     * factory tier, such as dissolving/washing/crystallizing): field {@code tier} is a {@code FactoryTier}.
     */
    private static final String MEKMM_ADVANCED_FACTORY_CLASS =
            "com.jerry.mekaf.common.tile.factory.base.TileEntityAdvancedFactoryBase";

    private static final ThreadLocal<ArrayDeque<Integer>> STACK = ThreadLocal.withInitial(ArrayDeque::new);

    private TierContext() {
    }

    /**
     * Pushes a machine capability mask (see {@link #machineMaskOf(Object)}). Calls must be paired with
     * {@link #pop()}.
     */
    public static void push(int machineMask) {
        int sanitized = machineMask & RecipeTiers.EVERYTHING_MASK;
        STACK.get().push(sanitized == 0 ? PLAIN_MACHINE_MASK : sanitized);
    }

    /** Pops the most recent machine capability mask. */
    public static void pop() {
        ArrayDeque<Integer> stack = STACK.get();
        if (!stack.isEmpty()) {
            stack.pop();
        }
        if (stack.isEmpty()) {
            // Do not keep the ThreadLocal around for threads that never query again.
            STACK.remove();
        }
    }

    /** @return the capability mask of the machine currently performing a lookup, or {@link #NO_CONTEXT}. */
    public static int current() {
        ArrayDeque<Integer> stack = STACK.get();
        return stack.isEmpty() ? NO_CONTEXT : stack.peek();
    }

    /** @return true when the recipe may be used by the machine in the current context. */
    public static boolean allows(Recipe<?> recipe) {
        int current = current();
        if (current == NO_CONTEXT) {
            // Nothing is asking (recipe viewers, JEI/EMI, the client, other API callers): no filtering.
            return true;
        }
        int mask = RecipeTiers.getAllowedMask(recipe);
        // A recipe is allowed when the machine can act as at least one of the recipe's allowed levels.
        // Default recipes are steam tier while Mekanism Steam Era is loaded (mask covers every level, steam
        // included); recipes explicitly declaring "无需" ("普通") carry every ordinary level but not the
        // steam bit, so a bare steam machine cannot run them until a pressure upgrade grants it "none".
        return (mask & current) != 0;
    }

    /** Erased-friendly variant of {@link #allows(Recipe)} for use inside mixins. */
    public static boolean allowsObject(Object recipe) {
        return !(recipe instanceof Recipe<?> r) || allows(r);
    }

    /**
     * Resolves the capability mask of a recipe lookup handler.
     * <ul>
     *     <li>Mekanism factories (including Evolved Mekanism's, which appends its factory tiers after
     *     ultimate) report their own level bit. We use the {@code FactoryTier} ordinal instead of the
     *     {@code BaseTier} ordinal because Evolved's base tiers are inserted after vanilla's
     *     {@code CREATIVE} entry.</li>
     *     <li>MekMM factories (its own machines as well as the {@code mekaf} advanced factories for machines
     *     that had no factory tier) and Mekanism Extras / Evolved Mekanism Extras factories are recognised
     *     reflectively (optional dependencies, no hard imports) by checking the class hierarchy and reading
     *     their {@code tier} enum field.</li>
     *     <li>Every other Mekanism machine (smelter, enrichment chamber, chemical infuser, ...) is not a
     *     factory and gets {@link #PLAIN_MACHINE_MASK}, so it cannot run {@code basic} recipes.</li>
     * </ul>
     * The result includes any pressure upgrade's tier boost (see {@link #baseMachineMaskOf(Object)} for the
     * un-boosted machine capabilities).
     */
    public static int machineMaskOf(Object handler) {
        int base = baseMachineMaskOf(handler);
        if (base == PLAIN_MACHINE_MASK || base == NO_CONTEXT) {
            return base;
        }
        int installed = PressureUpgrades.installedCount(handler);
        if (installed <= 0) {
            return base;
        }
        PressureUpgradeKind kind = PressureUpgrades.installedKind(handler);
        if (PressureUpgrades.isFineGrained() && kind.isPerTier()) {
            // Fine-grained: the upgrade only boosts the tier(s) of the variant actually installed, and only
            // when the machine's own tier matches the upgrade (stale/mismatched upgrades grant nothing).
            if ((base & kind.sourceMask()) == 0) {
                return base;
            }
            return base | PressureUpgrades.grantedMask(kind);
        }
        int jump = PressureUpgrades.jumpLevels(installed);
        if (jump <= 0) {
            return base;
        }
        return RecipeTiers.boostedMask(
                base,
                jump,
                PressureUpgrades.allowsExtras(kind),
                PressureUpgrades.allowsEvolved(kind)
        );
    }

    /**
     * @return true when the machine has a factory tier (vanilla or add-on factory); {@code false} for
     *         ordinary machines such as the smelter or enrichment chamber. Only tiered machines may install
     *         pressure upgrades.
     */
    public static boolean isTieredMachine(Object handler) {
        if (handler == null) {
            return false;
        }
        // Type-based check so this also works while a machine is still being constructed (the concrete
        // tier field is only assigned after the super constructor ran, which is when the upgrade
        // component asks for the supported upgrades).
        return handler instanceof TileEntityFactory<?> || addonFactoryKind(handler) != 0 || isSteamMachine(handler);
    }

    /** @return the machine's own capabilities, ignoring any installed pressure upgrades. */
    public static int baseMachineMaskOf(Object handler) {
        if (handler instanceof TileEntityFactory<?> factory && factory.tier != null) {
            return factoryTierMask(factory.tier.ordinal());
        }
        if (handler != null) {
            Integer addon = addonFactoryMask(handler);
            if (addon != null) {
                return addon;
            }
            if (isSteamMachine(handler)) {
                // Steam machines sit one level below "none": ordinary recipes are steam tier and run as-is,
                // while "无需" ("普通") recipes need a steam pressure upgrade to grant the "none" level.
                return STEAM_MACHINE_MASK;
            }
        }
        return PLAIN_MACHINE_MASK;
    }

    /**
     * @return true when the handler is a steam machine of the Mekanism Steam Era add-on. Purely
     *         name-based (class hierarchy and implemented interfaces), so the add-on stays optional.
     */
    private static boolean isSteamMachine(Object handler) {
        if (handler == null) {
            return false;
        }
        for (Class<?> cls = handler.getClass(); cls != null; cls = cls.getSuperclass()) {
            if (STEAM_MACHINE_CLASS.equals(cls.getName())) {
                return true;
            }
            for (Class<?> implemented : cls.getInterfaces()) {
                if (STEAM_MACHINE_INTERFACE.equals(implemented.getName())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Maps Mekanism's {@code FactoryTier} ordinal to a machine capability mask. Vanilla tiers are 0..3;
     * Evolved Mekanism appends its five factory tiers after them (ordinals 4..8), which live on this mod's
     * own Evolved axis ({@link RecipeTiers#OVERCLOCKED}..{@link RecipeTiers#CREATIVE}).
     */
    private static int factoryTierMask(int ordinal) {
        if (ordinal <= RecipeTiers.ULTIMATE) {
            return RecipeTiers.bitOf(Math.max(0, ordinal));
        }
        int evolved = RecipeTiers.OVERCLOCKED + (ordinal - (RecipeTiers.ULTIMATE + 1));
        return RecipeTiers.bitOf(Math.min(evolved, RecipeTiers.MAX_TIER));
    }

    /**
     * @return which add-on factory family the handler belongs to: 1 = Mekanism Extras, 2 = Evolved
     *         Mekanism Extras, 3 = MekMM / mekaf, 0 = not an add-on factory. Purely class-name based,
     *         so it does not depend on the tile's {@code tier} field having been assigned yet.
     */
    private static int addonFactoryKind(Object handler) {
        final int extras = 1;
        final int emExtras = 2;
        final int mekmm = 3;
        for (Class<?> cls = handler.getClass(); cls != null; cls = cls.getSuperclass()) {
            String name = cls.getName();
            if (EXTRAS_FACTORY_CLASS.equals(name)
                    || EXTRAS_ADVANCED_FACTORY_CLASS.equals(name)
                    || EXTRAS_MORE_MACHINE_FACTORY_CLASS.equals(name)) {
                return extras;
            }
            if (EMEXTRAS_FACTORY_CLASS.equals(name)) {
                return emExtras;
            }
            if (MEKMM_FACTORY_CLASS.equals(name) || MEKMM_ADVANCED_FACTORY_CLASS.equals(name)) {
                return mekmm;
            }
        }
        return 0;
    }

    /** @return the capability mask of an add-on factory, or {@code null} when the handler is not one. */
    private static Integer addonFactoryMask(Object handler) {
        int kind = addonFactoryKind(handler);
        if (kind == 0) {
            return null;
        }
        Object tier = readField(handler, "tier");
        if (!(tier instanceof Enum<?> enumTier)) {
            return null;
        }
        int ordinal = enumTier.ordinal();
        if (kind == 1) {
            // Absolute .. infinite (ordinal 0..3).
            return RecipeTiers.bitOf(RecipeTiers.ABSOLUTE + Math.max(0, Math.min(3, ordinal)));
        }
        if (kind == 2) {
            // Hybrid tiers: ABSOLUTE_OVERCLOCKED, SUPREME_QUANTUM, COSMIC_DENSE, INFINITE_MULTIVERSAL.
            int rank = Math.max(0, Math.min(3, ordinal));
            return RecipeTiers.bitOf(RecipeTiers.ABSOLUTE + rank)
                    | RecipeTiers.bitOf(RecipeTiers.OVERCLOCKED + rank);
        }
        // MekMM / mekaf factories use vanilla FactoryTier (plus Evolved's appended tiers when present).
        return factoryTierMask(ordinal);
    }

    /** Reflectively reads an instance field, walking up the hierarchy. Returns {@code null} on any failure. */
    private static Object readField(Object target, String fieldName) {
        Class<?> cls = target.getClass();
        while (cls != null) {
            try {
                Field field = cls.getDeclaredField(fieldName);
                field.setAccessible(true);
                return field.get(target);
            } catch (NoSuchFieldException e) {
                cls = cls.getSuperclass();
            } catch (IllegalAccessException e) {
                return null;
            }
        }
        return null;
    }
}
