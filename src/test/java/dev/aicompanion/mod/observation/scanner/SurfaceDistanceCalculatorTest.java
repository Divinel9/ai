package dev.aicompanion.mod.observation.scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class SurfaceDistanceCalculatorTest {
    @Test
    void testUnderground30Blocks() {
        assertEquals(30, SurfaceDistanceCalculator.calculateSurfaceDistance(94, 64));
    }
}
