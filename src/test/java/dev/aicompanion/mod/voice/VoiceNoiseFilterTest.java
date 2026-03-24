package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Test;

final class VoiceNoiseFilterTest {
    @Test
    void silentPcmIsDetectedAsSilent() {
        assertTrue(VoiceNoiseFilter.isSilent(new byte[320], config(-40.0D)));
    }

    @Test
    void sineWavePcmPassesNoiseGate() {
        assertFalse(VoiceNoiseFilter.isSilent(sineWavePcm(160, 12_000), config(-40.0D)));
    }

    @Test
    void thresholdBoundaryCountsAsAudible() {
        byte[] pcm = sineWavePcm(160, 327);
        double rmsDb = VoiceNoiseFilter.computeRmsDb(pcm);

        assertFalse(VoiceNoiseFilter.isSilent(pcm, config(rmsDb)));
    }

    @Test
    void filterNoiseDropsSilentPayloadAndKeepsAudiblePayload() {
        byte[] silent = new byte[320];
        byte[] audible = sineWavePcm(160, 12_000);

        assertTrue(VoiceNoiseFilter.filterNoise(silent).length == 0);
        assertTrue(VoiceNoiseFilter.filterNoise(audible).length > 0);
    }

    private VoiceRuntimeConfig config(double audioMinRmsDb) {
        return new VoiceRuntimeConfig(
            Optional.empty(),
            "test",
            "https://example.invalid",
            "stt",
            "ko",
            0.60D,
            "tts",
            "voice",
            "pcm",
            1.0D,
            audioMinRmsDb,
            2,
            0L,
            5,
            30_000L,
            Duration.ofSeconds(1),
            Duration.ofSeconds(1),
            8_000L,
            6.0D
        );
    }

    private byte[] sineWavePcm(int samples, int amplitude) {
        ByteBuffer buffer = ByteBuffer.allocate(samples * 2).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < samples; i++) {
            double radians = (2.0D * Math.PI * i) / Math.max(1, samples);
            buffer.putShort((short) Math.round(Math.sin(radians) * amplitude));
        }
        return buffer.array();
    }
}
