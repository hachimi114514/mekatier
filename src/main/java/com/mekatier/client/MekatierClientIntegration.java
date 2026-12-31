package com.mekatier.client;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * Client-only glue for in-game configuration editing.
 *
 * <p>Mekatier uses a plain NeoForge {@code ModConfigSpec} config, which is the lingua franca of in-game
 * editors: Configured and Another Config Manager both discover it automatically and generate their own
 * screen for the mod, so no editor-specific code is needed. The only thing an editor cannot guess is
 * localization, which is supplied through {@code .translation(...)} keys and language files.
 *
 * <p>When neither Configured nor Another Config Manager is installed, NeoForge's built-in
 * {@link ConfigurationScreen} is registered as the mod list "Config" button target. When either editor is
 * present we deliberately do not register a factory, because both editors skip mods that already provide an
 * {@code IConfigScreenFactory} and we want their (richer) screens to be used instead.
 */
public final class MekatierClientIntegration {
    private static final String[] CONFIG_EDITOR_MODS = {"configured", "another_config_manager"};

    private MekatierClientIntegration() {
    }

    public static void registerConfigScreen(ModContainer container) {
        for (String modId : CONFIG_EDITOR_MODS) {
            if (ModList.get().isLoaded(modId)) {
                return;
            }
        }
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
