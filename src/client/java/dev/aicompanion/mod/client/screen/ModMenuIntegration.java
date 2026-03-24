package dev.aicompanion.mod.client.screen;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Optional Mod Menu integration.
 * When Mod Menu is installed, this provides a config button on the mod list.
 * If Mod Menu is not present the class is never loaded, so the mod still works.
 */
public final class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return CompanionConfigScreen::new;
    }
}
