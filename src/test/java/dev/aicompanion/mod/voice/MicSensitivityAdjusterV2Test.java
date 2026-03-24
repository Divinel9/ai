package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class MicSensitivityAdjusterV2Test {
    @Test
    void testCalibration() {
        double sensitivity = new MicSensitivityAdjuster().calibrate(new double[] {0.2D, 0.3D, 0.4D});
        assertTrue(sensitivity >= 0.1D);
    }
}
