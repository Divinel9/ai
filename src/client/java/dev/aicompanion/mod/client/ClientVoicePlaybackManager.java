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
    private static final AudioFormat PCM_24K_MONO = new AudioFormat(24_000, 16, 1, true, false);

    private ClientVoicePlaybackManager() {
    }

    public static void play(VoicePlaybackS2CPayload payload) {
        if (payload.audioBytes() == null || payload.audioBytes().length == 0) {
            return;
        }

        Thread playbackThread = new Thread(() -> {
            try {
                if (looksLikeWav(payload.audioBytes())) {
                    playWav(payload.audioBytes());
                } else {
                    playPcm(payload.audioBytes());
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
