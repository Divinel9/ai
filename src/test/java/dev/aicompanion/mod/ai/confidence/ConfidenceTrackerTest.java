package dev.aicompanion.mod.ai.confidence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

final class ConfidenceTrackerTest {
    @Test void testInitialConfidence() {
        assertEquals(0.5D, new ConfidenceTracker().getConfidence(), 1.0E-9D);
    }

    @Test void successAndFailureAdjustConfidence() {
        ConfidenceTracker tracker = new ConfidenceTracker();
        tracker.recordSuccess();
        tracker.recordSuccess();
        tracker.recordSuccess();
        assertEquals(0.65D, tracker.getConfidence(), 1.0E-9D);
        tracker.recordFailure();
        assertEquals(0.55D, tracker.getConfidence(), 1.0E-9D);
    }

    @Test void trackerClampsToBounds() {
        ConfidenceTracker tracker = new ConfidenceTracker();
        for (int i = 0; i < 20; i++) tracker.recordSuccess();
        assertEquals(1.0D, tracker.getConfidence(), 1.0E-9D);
        for (int i = 0; i < 20; i++) tracker.recordFailure();
        assertEquals(0.0D, tracker.getConfidence(), 1.0E-9D);
    }

    @Test void testSuccessFailure() {
        ConfidenceTracker tracker = new ConfidenceTracker();
        tracker.recordSuccess();
        assertEquals(0.55D, tracker.getConfidence(), 1.0E-9D);
        tracker.recordFailure();
        assertEquals(0.45D, tracker.getConfidence(), 1.0E-9D);
    }

    @Test void testConsecutiveSuccessExcited() {
        ConfidenceTracker tracker = new ConfidenceTracker();
        for (int i = 0; i < 5; i++) {
            tracker.recordSuccess();
        }
        assertEquals(EmotionState.EXCITED, tracker.checkConsecutiveSuccesses());
    }

    @Test void testConfidenceDisplayCode() {
        ConfidenceTracker tracker = new ConfidenceTracker();
        for (int i = 0; i < 6; i++) {
            tracker.recordSuccess();
        }
        assertTrue(tracker.getConfidenceDisplayCode().startsWith("confidence:display:"));
        assertEquals("confidence:display:high", tracker.getConfidenceDisplayCode());
    }
}
