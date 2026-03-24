package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class OverflowPreventionGuardTest {
    @Test
    void testValueClamped() {
        int clamped = new OverflowPreventionGuard().clampValue(120, 0, 100, "score");

        assertEquals(100, clamped);
    }
}
