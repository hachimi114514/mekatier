package com.mekatier.mixin;

import mekanism.common.recipe.lookup.cache.AbstractInputRecipeCache;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.jetbrains.annotations.Nullable;

/**
 * Exposes {@code AbstractInputRecipeCache#initCacheIfNeeded} to the cache mixins, which re-implement a few
 * lookup methods to add tier filtering.
 */
@Mixin(value = AbstractInputRecipeCache.class, remap = false)
public interface AbstractInputRecipeCacheInvoker {
    @Invoker("initCacheIfNeeded")
    void mekatier$initCacheIfNeeded(@Nullable Level world);
}
