package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class VoiceNoiseFilterV2Test {
    @Test
    void testNoiseFiltering() {
        assertEquals("noise.filter", VoiceNoiseFilter.filterNoise("음 어", 0.2D));
        assertEquals("광질 시작", VoiceNoiseFilter.filterNoise("광질 시작", 0.9D));
    }
}
