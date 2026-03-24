package dev.aicompanion.mod.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class ProfileScreenKeybinds {
    private static final KeyBinding OPEN_PROFILE = KeyBindingHelper.registerKeyBinding(new KeyBinding(
        "key.ai-companion.profile",
        InputUtil.Type.KEYSYM,
        GLFW.GLFW_KEY_HOME,
        "category.ai-companion"
    ));

    private ProfileScreenKeybinds() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (OPEN_PROFILE.wasPressed()) {
                MinecraftClient.getInstance().setScreen(new CompanionProfileScreen());
            }
        });
    }
}
