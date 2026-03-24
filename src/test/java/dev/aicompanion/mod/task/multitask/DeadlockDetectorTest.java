package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class DeadlockDetectorTest {
    @Test
    void testCyclicWaitDetected() {
        assertTrue(new DeadlockDetector().detectDeadlock(
            Map.of("a", List.of("b"), "b", List.of("a"))
        ).isPresent());
    }
}
