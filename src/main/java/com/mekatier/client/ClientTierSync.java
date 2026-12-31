package com.mekatier.client;

import com.mekatier.api.TierRule;
import com.mekatier.core.RecipeTierCache;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/**
 * Client-only payload handler. Only ever loaded (and executed) on the client.
 */
public final class ClientTierSync {
    private ClientTierSync() {
    }

    public static void apply(Map<ResourceLocation, TierRule> rules) {
        RecipeTierCache.replaceAll(rules);
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getConnection() != null) {
            // Recipes may have arrived before this payload; stamp them now. If they arrive later, the
            // RecipeManager#replaceRecipes hook stamps them using the cache.
            RecipeTierCache.stampAll(minecraft.getConnection().getRecipeManager().getRecipes());
        }
    }
}
