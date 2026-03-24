package dev.aicompanion.mod.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/**
 * Registers a keybind (default: U) to open the voice transcript input screen.
 * This screen allows players to type text that is sent to the companion's
 * dialogue runtime as if it were spoken via the microphone.
 */
public final class VoiceTranscriptKeybinds {
    private static final KeyBinding OPEN_TRANSCRIPT = KeyBindingHelper.registerKeyBinding(new KeyBinding(
        "key.ai-companion.voice_transcript",
        InputUtil.Type.KEYSYM,
        GLFW.GLFW_KEY_U,
        "category.ai-companion"
    ));

    private VoiceTranscriptKeybinds() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (OPEN_TRANSCRIPT.wasPressed()) {
                MinecraftClient.getInstance().setScreen(new VoiceTranscriptScreen());
            }
        });
    }
}
