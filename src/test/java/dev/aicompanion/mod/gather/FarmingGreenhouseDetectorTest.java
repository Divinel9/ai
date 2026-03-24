package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class FarmingGreenhouseDetectorTest {
    @Test
    void testDetectGreenhouse() {
        FarmingGreenhouseDetector detector = new FarmingGreenhouseDetector();

        assertTrue(detector.detectGreenhouse(5, 1));
        assertFalse(detector.detectGreenhouse(3, 0));
        assertFalse(detector.detectGreenhouse(6, 2));
    }
}
