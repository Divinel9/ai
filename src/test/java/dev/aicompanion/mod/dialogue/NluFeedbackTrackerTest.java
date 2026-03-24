package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class NluFeedbackTrackerTest {
    @Test void testFeedbackAccuracy() {
        NluFeedbackTracker tracker = new NluFeedbackTracker();
        tracker.recordParseFeedback("a", true);
        tracker.recordParseFeedback("b", false);
        tracker.recordParseFeedback("c", true);
        assertEquals(2.0D / 3.0D, tracker.getParseAccuracy(), 1.0E-6D);
    }

    @Test
    void testFeedbackRecording() {
        NluFeedbackTracker tracker = new NluFeedbackTracker();
        tracker.recordFeedback("나무 캐", "mine", true);
        tracker.recordFeedback("돌 캐", "mine", false);
        assertEquals(0.5D, tracker.getParseAccuracy(), 1.0E-6D);
    }

    @Test
    void testAccuracyReport() {
        NluFeedbackTracker tracker = new NluFeedbackTracker();
        tracker.recordFeedback("나무 캐", "mine", true);
        tracker.recordFeedback("싸워", "combat", false);
        assertTrue(tracker.generateAccuracyReport().contains("mine@1.00"));
    }
}
