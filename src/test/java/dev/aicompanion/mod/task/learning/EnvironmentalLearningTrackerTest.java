package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class EnvironmentalLearningTrackerTest {
    @Test
    void testDesertMiningRate() {
        EnvironmentalLearningTracker tracker = new EnvironmentalLearningTracker();
        tracker.recordEnvironmentOutcome("desert", "mining", true);
        tracker.recordEnvironmentOutcome("desert", "mining", true);
        tracker.recordEnvironmentOutcome("desert", "mining", false);

        assertTrue(tracker.getSuccessRate("desert", "mining") > 0.6f);
    }

    @Test
    void biomeDefaultsAndWeatherBiasShareEnvironmentalSurface() {
        EnvironmentalLearningTracker tracker = new EnvironmentalLearningTracker();

        assertEquals("gather_water", tracker.recommendTask("desert", "clear", "day"));
        assertEquals("move_careful", tracker.recommendTask("jungle", "clear", "day"));
        assertEquals("warmup", tracker.recommendTask("snowy_plains", "snow", "day"));

        tracker.recordEnvironmentOutcome("desert", "thunder", "night", "return_home", true);
        tracker.recordEnvironmentOutcome("desert", "thunder", "night", "return_home", true);
        tracker.recordEnvironmentOutcome("desert", "thunder", "night", "return_home", true);

        assertEquals("return_home", tracker.recommendTask("desert", "thunder", "night"));
        assertTrue(tracker.actionBias("desert", "thunder", "night", "return_home") > 0.0D);
    }
}
