package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class MicSensitivityAdjusterTest {
    @Test void testAutoAdjust() {
        double sensitivity = new MicSensitivityAdjuster().adjustSensitivity(0.9D);
        assertTrue(sensitivity < 0.5D);
    }
}
