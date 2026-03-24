package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class SttPostProcessorV2Test {
    @Test
    void testMinecraftTermCorrection() {
        assertEquals("다이아몬드 곡괭이", SttPostProcessor.correctMinecraftTerms("다이아 곡괭이"));
    }
}
