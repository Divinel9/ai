package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class PlayerDislikeTrackerV2Test {
    @Test
    void testDislikeRecording() {
        PlayerDislikeTracker tracker = new PlayerDislikeTracker();
        tracker.recordDislike("action.break", 2.0D);
        assertEquals("dislike.mild", tracker.getDislikeWarningCode("action.break", 1));
    }

    @Test
    void testDislikeWarningEscalation() {
        PlayerDislikeTracker tracker = new PlayerDislikeTracker();
        tracker.recordDislike("action.break", 2.0D);
        tracker.recordDislike("action.break", 2.0D);
        tracker.recordDislike("action.break", 2.0D);
        assertEquals("dislike.annoyed", tracker.getDislikeWarningCode("action.break", 3));
    }
}
