package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class PlateauDetectorTest {
    @Test
    void testPlateauDetected() {
        boolean plateau = new PlateauDetector().isOnPlateau("mining", List.of(40, 41, 40, 42, 41), 5);

        assertTrue(plateau);
    }
}
