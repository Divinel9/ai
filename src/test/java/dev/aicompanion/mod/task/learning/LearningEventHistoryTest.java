package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class LearningEventHistoryTest {
    @Test
    void testEventRecorded() {
        LearningEventHistory history = new LearningEventHistory();
        history.recordEvent(new LearningEventHistory.LearningEvent("mining", "trial", 0.2f, 120L, "learning:event:mining"));

        assertEquals(1, history.getEvents("mining", 10).size());
    }
}
