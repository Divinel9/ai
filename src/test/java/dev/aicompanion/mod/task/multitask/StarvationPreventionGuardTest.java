package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class StarvationPreventionGuardTest {
    @Test
    void testStarvedTaskDetected() {
        assertTrue(new StarvationPreventionGuard().checkStarvation(
            Map.of("mine", 0L),
            StarvationPreventionGuard.STARVATION_THRESHOLD_TICKS + 1L
        ).isPresent());
    }
}
