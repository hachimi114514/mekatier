package com.mekatier.mixin;

import com.mekatier.core.TierContext;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.recipe.IMekanismRecipeTypeProvider;
import mekanism.common.util.InventoryUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Optional compatibility with Evolved Mekanism's alloying factory ({@code basic..creative_alloying_factory}).
 *
 * <p>The factory is a Mekanism {@code TileEntityFactory} (its tier is read from the {@code FactoryTier} ordinal),
 * so its recipe loops are already tier aware. One hole remains: when the factory sorts its inventory it calls
 * {@code findRecipe(int, ItemStack, IInventorySlot, IInventorySlot)}, which asks Evolved Mekanism's own
 * {@code IFindRecipes#findTypeBasedRecipe(Level, A, B, C, Predicate)}. That helper checks the per-ingredient
 * caches (covered by {@code BaseInputCacheMixin}) but scans its "complex ingredient" set with the plain
 * predicate only, so an alloying recipe above the factory's tier could still be picked as the "expected output".
 *
 * <p>The whole method is re-implemented at {@code HEAD} through reflection and the lookup predicate is wrapped
 * with {@link TierContext#allowsObject(Object)}. Reflection keeps this mixin free of compile-time references to
 * Evolved Mekanism types, and {@code require = 0} makes the injection a silent no-op if a future addon update
 * changes the method signature (the fallback simply runs the original method). {@code @Pseudo} makes Mixin skip
 * the mixin entirely when Evolved Mekanism is not installed.
 */
@Pseudo
@Mixin(targets = "fr.iglee42.evolvedmekanism.tiles.factory.TileEntityAlloyingFactory", remap = false)
public abstract class EvolvedAlloyingFactoryMixin {
    private static final Map<Class<?>, Method> MEKATIER$GET_OUTPUT = new ConcurrentHashMap<>();

    private static volatile Field mekatier$extraSlot;
    private static volatile Field mekatier$secondExtraSlot;
    private static volatile Method mekatier$findTypeBasedRecipe;

    @Shadow(remap = false)
    public abstract IMekanismRecipeTypeProvider<?, ?, ?> getRecipeType();

    @Inject(
            method = "findRecipe(ILnet/minecraft/world/item/ItemStack;Lmekanism/api/inventory/IInventorySlot;Lmekanism/api/inventory/IInventorySlot;)Lfr/iglee42/evolvedmekanism/recipes/AlloyerRecipe;",
            at = @At("HEAD"),
            cancellable = true,
            require = 0,
            remap = false
    )
    private void mekatier$findRecipeWithTierFilter(
            int process,
            ItemStack stack,
            IInventorySlot slot1,
            IInventorySlot slot2,
            CallbackInfoReturnable<Object> cir
    ) {
        try {
            Level level = ((BlockEntity) (Object) this).getLevel();
            if (level == null) {
                return;
            }
            Field extraField = mekatier$extraSlot;
            Field secondField = mekatier$secondExtraSlot;
            if (extraField == null || secondField == null) {
                Class<?> clazz = this.getClass();
                extraField = clazz.getDeclaredField("extraSlot");
                extraField.setAccessible(true);
                secondField = clazz.getDeclaredField("secondExtraSlot");
                secondField.setAccessible(true);
                mekatier$extraSlot = extraField;
                mekatier$secondExtraSlot = secondField;
            }
            ItemStack extra = ((IInventorySlot) extraField.get(this)).getStack();
            ItemStack second = ((IInventorySlot) secondField.get(this)).getStack();
            ItemStack target = slot1.getStack();

            Predicate<Object> predicate = recipe ->
                    TierContext.allowsObject(recipe) && mekatier$produces(recipe, stack, extra, second, target);

            Object cache = getRecipeType().getInputCache();
            Method lookup = mekatier$findTypeBasedRecipe;
            if (lookup == null) {
                lookup = cache.getClass().getMethod(
                        "findTypeBasedRecipe", Level.class, Object.class, Object.class, Object.class, Predicate.class);
                lookup.setAccessible(true);
                mekatier$findTypeBasedRecipe = lookup;
            }
            cir.setReturnValue(lookup.invoke(cache, level, stack, extra, second, predicate));
        } catch (Throwable ignored) {
            // Fall back to the original implementation if Evolved Mekanism changes shape.
        }
    }

    private static boolean mekatier$produces(
            Object recipe, ItemStack main, ItemStack extra, ItemStack second, ItemStack target
    ) {
        Method getOutput = MEKATIER$GET_OUTPUT.get(recipe.getClass());
        if (getOutput == null) {
            try {
                getOutput = recipe.getClass().getMethod(
                        "getOutput", ItemStack.class, ItemStack.class, ItemStack.class);
                getOutput.setAccessible(true);
            } catch (NoSuchMethodException e) {
                // Unknown recipe shape: keep the original predicate semantics (always allow).
                return true;
            }
            MEKATIER$GET_OUTPUT.put(recipe.getClass(), getOutput);
        }
        try {
            ItemStack output = (ItemStack) getOutput.invoke(recipe, main, extra, second);
            return InventoryUtils.areItemsStackable(output, target);
        } catch (Throwable t) {
            return false;
        }
    }
}
