package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class SarcasmDetectorTest {
    @Test
    void detectsSarcasmMarkers() {
        SarcasmDetector detector = new SarcasmDetector();
        assertTrue(detector.detect("yeah right, great job").sarcastic());
    }
}
