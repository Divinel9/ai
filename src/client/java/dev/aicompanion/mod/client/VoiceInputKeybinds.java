package dev.aicompanion.mod.client;

import dev.aicompanion.mod.network.VoiceAudioC2SPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class VoiceInputKeybinds {
    private static final KeyBinding VOICE_PTT = KeyBindingHelper.registerKeyBinding(new KeyBinding(
        "key.ai-companion.voice_record",
        InputUtil.Type.KEYSYM,
        GLFW.GLFW_KEY_V,
        "category.ai-companion"
    ));
    private static final ClientMicrophoneCaptureSession MICROPHONE = new ClientMicrophoneCaptureSession();
    private static boolean wasHeld;

    private VoiceInputKeybinds() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean held = isKeyHeld(client);
            if (held && !wasHeld) {
                startRecording(client);
            } else if (!held && wasHeld) {
                stopAndSend(client);
            }
            wasHeld = held;
        });
    }

    private static boolean isKeyHeld(MinecraftClient client) {
        if (client.currentScreen != null || client.player == null) {
            return false;
        }
        long window = client.getWindow().getHandle();
        return InputUtil.isKeyPressed(window, GLFW.GLFW_KEY_V);
    }

    private static void startRecording(MinecraftClient client) {
        if (client.player == null) {
            return;
        }
        boolean started = MICROPHONE.start();
        if (!started) {
            client.player.sendMessage(Text.literal("\ub9c8\uc774\ud06c\ub97c \uc5f4\uc9c0 \ubabb\ud588\uc5b4. \uc785\ub825 \uc7a5\uce58\ub97c \ud655\uc778\ud574 \uc918."), false);
        }
    }

    private static void stopAndSend(MinecraftClient client) {
        if (client.player == null) {
            return;
        }
        if (!MICROPHONE.isRecording()) {
            return;
        }
        byte[] wavBytes = MICROPHONE.stop();
        if (wavBytes.length == 0) {
            client.player.sendMessage(Text.literal("\ubcf4\ub0bc \uc74c\uc131\uc774 \ube44\uc5b4 \uc788\uc5b4. \uc870\uae08 \ub354 \uae38\uac8c \ub9d0\ud574 \uc918."), false);
            return;
        }
        ClientPlayNetworking.send(new VoiceAudioC2SPayload("ko-KR", wavBytes));
        client.player.sendMessage(Text.literal("\ub179\uc74c\ud55c \uc74c\uc131\uc744 \uc11c\ubc84 \uc804\uc0ac \ub7f0\ud0c0\uc784\uc73c\ub85c \ubcf4\ub0c8\uc5b4."), false);
    }
}
