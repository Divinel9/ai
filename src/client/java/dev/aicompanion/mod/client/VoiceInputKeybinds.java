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
    private static final KeyBinding TOGGLE_MIC = KeyBindingHelper.registerKeyBinding(new KeyBinding(
        "key.ai-companion.voice_record",
        InputUtil.Type.KEYSYM,
        GLFW.GLFW_KEY_V,
        "category.ai-companion"
    ));
    private static final KeyBinding OPEN_TRANSCRIPT = KeyBindingHelper.registerKeyBinding(new KeyBinding(
        "key.ai-companion.voice_transcript",
        InputUtil.Type.KEYSYM,
        GLFW.GLFW_KEY_P,
        "category.ai-companion"
    ));
    private static final ClientMicrophoneCaptureSession MICROPHONE = new ClientMicrophoneCaptureSession();

    private VoiceInputKeybinds() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (TOGGLE_MIC.wasPressed()) {
                toggleRecording(client);
            }
            while (OPEN_TRANSCRIPT.wasPressed()) {
                client.setScreen(new VoiceTranscriptScreen());
            }
        });
    }

    private static void toggleRecording(MinecraftClient client) {
        if (client.player == null) {
            return;
        }

        if (!MICROPHONE.isRecording()) {
            boolean started = MICROPHONE.start();
            client.player.sendMessage(Text.literal(started ? "마이크 녹음을 시작했어. 다시 눌러 보내 줘." : "마이크를 열지 못했어. 입력 장치를 확인해 줘."), false);
            return;
        }

        byte[] wavBytes = MICROPHONE.stop();
        if (wavBytes.length == 0) {
            client.player.sendMessage(Text.literal("보낼 음성이 비어 있어. 조금 더 길게 말해 줘."), false);
            return;
        }

        ClientPlayNetworking.send(new VoiceAudioC2SPayload("ko-KR", wavBytes));
        client.player.sendMessage(Text.literal("녹음한 음성을 서버 전사 런타임으로 보냈어."), false);
    }
}
