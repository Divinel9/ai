package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class SocialLearningTrackerTest {
    @Test
    void testHighQualityDemoBonus() {
        float gain = new SocialLearningTracker().learnSocially("building", 0.9f);

        assertTrue(gain > 0.05f);
    }
}
