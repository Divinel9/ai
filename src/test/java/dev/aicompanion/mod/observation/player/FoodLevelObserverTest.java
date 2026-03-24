package dev.aicompanion.mod.observation.player;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class FoodLevelObserverTest {
    @Test
    void testStarvingDetected() {
        FoodLevelObserver.FoodReport report = FoodLevelObserver.observeFoodLevel(0, 0.0F);
        assertTrue(report.starving());
    }
}
