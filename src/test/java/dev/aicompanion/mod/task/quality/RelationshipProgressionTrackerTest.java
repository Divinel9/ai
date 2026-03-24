package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class RelationshipProgressionTrackerTest {
    @Test
    void testTrustIncreaseDetected() {
        float progression = new RelationshipProgressionTracker().trackProgression(20.0f, 10.0f, 6000L);

        assertTrue(progression > 0.0f);
    }
}
