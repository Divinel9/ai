package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class SpeakingAnimationTest {
    @Test void testHeadNod() {
        float pitch = new SpeakingAnimation().nodHead(3L);
        assertTrue(Math.abs(pitch) <= 5.0D);
    }
}
