package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class FarmingFloodDetectorTest {
    @Test
    void testDetectFlood() {
        FarmingFloodDetector detector = new FarmingFloodDetector();

        assertTrue(detector.detectFlood(3));
        assertFalse(detector.detectFlood(2));
    }
}
