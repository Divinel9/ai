package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

final class StateCorruptionDetectorTest {
    @Test
    void testNegativeHealthDetected() {
        Optional<String> corruption = new StateCorruptionDetector().detectCorruption(null);

        assertTrue(corruption.isPresent());
        assertTrue(corruption.get().startsWith("quality:corruption:"));
    }
}
