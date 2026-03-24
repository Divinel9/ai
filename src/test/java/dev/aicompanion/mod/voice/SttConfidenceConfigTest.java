package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class SttConfidenceConfigTest {
    @Test void testDefaultConfidence() {
        assertEquals(0.6D, new SttConfidenceConfig().getMinConfidence(), 1.0E-6D);
    }
}
