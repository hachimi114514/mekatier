package com.mekatier;

import com.mekatier.client.MekatierClientIntegration;
import com.mekatier.core.PressureUpgradeDataLoader;
import com.mekatier.net.MekatierNetwork;
import com.mekatier.registry.MekatierRegistry;
import com.mojang.logging.LogUtils;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import org.slf4j.Logger;

/**
 * Entry point of the mod. It adds an optional pressure upgrade item (see {@code MekatierConfig}) and
 * extends Mekanism recipes with an optional {@code requiredTier} field which Mekanism's recipe lookup
 * respects; the client receives the resulting tiers for the JEI overlay.
 */
@Mod(MekatierMod.MODID)
public class MekatierMod {
    public static final String MODID = "mekatier";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MekatierMod(IEventBus modBus, ModContainer modContainer) {
        // STARTUP config is loaded immediately on registration, which lets us decide whether the pressure
        // upgrade item is registered at all (registry events fire later).
        modContainer.registerConfig(ModConfig.Type.STARTUP, MekatierConfig.SPEC);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            // Registers NeoForge's built-in configuration screen as a fallback for the mod list "Config"
            // button; Configured / Another Config Manager provide their own screens when installed.
            MekatierClientIntegration.registerConfigScreen(modContainer);
        }
        MekatierRegistry.register(modBus);
        modBus.addListener(MekatierNetwork::register);
        NeoForge.EVENT_BUS.addListener(MekatierNetwork::onDatapackSync);
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> event.addListener(new PressureUpgradeDataLoader()));
        LOGGER.info("Mekanism Recipe Tier loaded: recipes may declare an optional \"requiredTier\" in namespace:keyword form, e.g. \"mekanism:basic\", \"mekanism_extras:absolute\" or \"evolvedmekanism:quantum\".");
        if (!MekatierConfig.registerPressureUpgrade()) {
            LOGGER.info("Pressure upgrade registration is disabled in mekatier-startup.toml.");
        } else {
            LOGGER.info("Pressure upgrade mode: {}", MekatierConfig.fineGrainedPressureUpgrades() ? "fine-grained" : "legacy");
        }
    }
}
