package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class EmotionalResilienceTrackerTest {
    @Test
    void testResilienceGrowth() {
        EmotionalResilienceTracker tracker = new EmotionalResilienceTracker();
        assertTrue(tracker.buildResilience("combat.start", 5) > 0.0D);
    }

    @Test
    void testImpactReduction() {
        EmotionalResilienceTracker tracker = new EmotionalResilienceTracker();
        tracker.buildResilience("combat.start", 5);
        assertTrue(tracker.getReducedImpact(10.0D, "combat.start") < 10.0D);
    }
}
