package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class LastInteractionTrackerV2Test {
    @Test
    void testDailyInteractionRecording() {
        LastInteractionTracker tracker = new LastInteractionTracker();
        tracker.recordDailyInteraction("interaction.mine", 100L);
        assertEquals(1, tracker.getDailyInteractionCount(100L));
    }

    @Test
    void testDailyInteractionBonus() {
        LastInteractionTracker tracker = new LastInteractionTracker();
        assertTrue(tracker.getDailyInteractionBonus(3) > 3.0D);
    }
}
