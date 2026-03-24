package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

final class SpatialAudioCalculatorTest {
    @Test
    void testVolumeByDistance() {
        SpatialAudioCalculator calculator = new SpatialAudioCalculator();
        assertEquals(1.0D, calculator.calculateVolume(2.0D), 1.0E-9D);
        assertTrue(calculator.calculateVolume(24.0D) < 1.0D);
    }

    @Test
    void testDirectionalPan() {
        SpatialAudioCalculator calculator = new SpatialAudioCalculator();
        double pan = calculator.calculatePan(Vec3d.ZERO, 0.0F, new Vec3d(10.0D, 0.0D, 0.0D));
        assertTrue(Math.abs(pan) <= 1.0D);
    }

    @Test
    void testPlaybackVolumeByDistance() {
        SpatialAudioCalculator calculator = new SpatialAudioCalculator();
        assertTrue(calculator.adjustPlaybackVolume(20.0D, 1.0D) < 1.0D);
    }
}
