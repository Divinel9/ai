package dev.aicompanion.mod.observation.scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class MoonPhaseTrackerTest {
    @Test
    void testFullMoonDetected() {
        assertEquals(MoonPhaseTracker.FULL_MOON_PHASE, MoonPhaseTracker.getMoonPhase(0L));
    }
}
