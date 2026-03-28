package dev.aicompanion.mod.client;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.network.VoicePlaybackS2CPayload;
import java.io.ByteArrayInputStream;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

public final class ClientVoicePlaybackManager {
    // OpenAI TTS "pcm" format: 24 kHz, 16-bit, mono, signed, little-endian
    private static final AudioFormat PCM_24K_MONO = new AudioFormat(24_000, 16, 1, true, false);

    private ClientVoicePlaybackManager() {
    }

    public static void play(VoicePlaybackS2CPayload payload) {
        if (payload.audioBytes() == null || payload.audioBytes().length == 0) {
            return;
        }

        Thread playbackThread = new Thread(() -> {
            try {
                byte[] audio = payload.audioBytes();
                if (looksLikeWav(audio)) {
                    playWav(audio);
                } else if (looksLikeMp3(audio)) {
                    // MP3 is not natively supported by Java AudioSystem.
                    // This means the TTS response_format is not set to "pcm".
                    // Log a clear error so the user knows to fix the config.
                    AiCompanionMod.LOGGER.error(
                        "[TTS] Received MP3 audio data ({} bytes) which Java cannot decode natively. "
                        + "Set OPENAI_TTS_RESPONSE_FORMAT=pcm or ensure config default is 'pcm'.",
                        audio.length);
                    MinecraftClient client = MinecraftClient.getInstance();
                    if (client.player != null) {
                        client.execute(() -> client.player.sendMessage(
                            Text.literal("[AI Companion] TTS 오디오 형식 오류: MP3는 재생 불가. PCM 형식으로 변경 필요."), false));
                    }
                } else {
                    playPcm(audio);
                }
            } catch (Exception exception) {
                AiCompanionMod.LOGGER.warn("Voice playback failed on the client.", exception);
                MinecraftClient client = MinecraftClient.getInstance();
                if (client.player != null) {
                    client.execute(() -> client.player.sendMessage(Text.literal("동료 음성 재생에 실패했어."), false));
                }
            }
        }, "ai-companion-tts-playback");
        playbackThread.setDaemon(true);
        playbackThread.start();
    }

    private static boolean looksLikeWav(byte[] bytes) {
        return bytes.length >= 12
            && bytes[0] == 'R'
            && bytes[1] == 'I'
            && bytes[2] == 'F'
            && bytes[3] == 'F'
            && bytes[8] == 'W'
            && bytes[9] == 'A'
            && bytes[10] == 'V'
            && bytes[11] == 'E';
    }

    /**
     * MP3 frames start with sync word 0xFFE0+ (11 bits set).
     * ID3 tags start with "ID3".
     */
    private static boolean looksLikeMp3(byte[] bytes) {
        if (bytes.length < 3) return false;
        // ID3 tag header
        if (bytes[0] == 'I' && bytes[1] == 'D' && bytes[2] == '3') return true;
        // MP3 frame sync: first 11 bits are 1 → first byte 0xFF, second byte 0xE0+
        return (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xE0) == 0xE0;
    }

    private static void playWav(byte[] bytes) throws Exception {
        try (AudioInputStream stream = AudioSystem.getAudioInputStream(new ByteArrayInputStream(bytes))) {
            AudioFormat sourceFormat = stream.getFormat();
            AudioFormat targetFormat = new AudioFormat(
                AudioFormat.Encoding.PCM_SIGNED,
                sourceFormat.getSampleRate(),
                16,
                sourceFormat.getChannels(),
                sourceFormat.getChannels() * 2,
                sourceFormat.getSampleRate(),
                false
            );
            try (AudioInputStream pcmStream = AudioSystem.getAudioInputStream(targetFormat, stream)) {
                playStream(pcmStream, targetFormat);
            }
        }
    }

    private static void playPcm(byte[] bytes) throws Exception {
        try (AudioInputStream stream = new AudioInputStream(new ByteArrayInputStream(bytes), PCM_24K_MONO, bytes.length / PCM_24K_MONO.getFrameSize())) {
            playStream(stream, PCM_24K_MONO);
        }
    }

    private static void playStream(AudioInputStream stream, AudioFormat format) throws Exception {
        DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
        try (SourceDataLine line = (SourceDataLine) AudioSystem.getLine(info)) {
            line.open(format);
            line.start();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = stream.read(buffer, 0, buffer.length)) != -1) {
                line.write(buffer, 0, read);
            }
            line.drain();
        }
    }
}
