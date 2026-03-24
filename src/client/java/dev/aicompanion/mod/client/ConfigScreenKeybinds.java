package dev.aicompanion.mod.client;

import dev.aicompanion.mod.client.screen.CompanionConfigScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/**
 * Registers a keybind (default: K) to open the companion config screen.
 */
public final class ConfigScreenKeybinds {
    private static final KeyBinding OPEN_CONFIG = KeyBindingHelper.registerKeyBinding(new KeyBinding(
        "key.ai-companion.config",
        InputUtil.Type.KEYSYM,
        GLFW.GLFW_KEY_K,
        "category.ai-companion"
    ));

    private ConfigScreenKeybinds() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (OPEN_CONFIG.wasPressed()) {
                MinecraftClient.getInstance().setScreen(
                    new CompanionConfigScreen(MinecraftClient.getInstance().currentScreen));
            }
        });
    }
}
