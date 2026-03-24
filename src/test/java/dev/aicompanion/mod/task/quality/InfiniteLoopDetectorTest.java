package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class InfiniteLoopDetectorTest {
    @Test
    void testRepeatingActionsDetected() {
        boolean loopDetected = new InfiniteLoopDetector().detectLoop(
            List.of("mine", "mine", "mine", "mine", "mine"),
            InfiniteLoopDetector.LOOP_REPETITION_THRESHOLD
        );

        assertTrue(loopDetected);
    }
}
