package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class EmotionHistoryBufferTest {
    @Test
    void testHistoryRecordAndRetrieval() {
        EmotionHistoryBuffer buffer = new EmotionHistoryBuffer();
        buffer.record(EmotionState.HAPPY, 10L);
        assertEquals(1, buffer.getHistory(5).size());
    }

    @Test
    void testPatternAnalysis() {
        EmotionHistoryBuffer buffer = new EmotionHistoryBuffer();
        buffer.record(EmotionState.ALERT, 1L);
        buffer.record(EmotionState.ALERT, 2L);
        buffer.record(EmotionState.ALERT, 3L);
        assertTrue(buffer.analyzePattern().contains("alert"));
    }

    @Test
    void testDailyEmotionAverage() {
        EmotionHistoryBuffer buffer = new EmotionHistoryBuffer();
        buffer.record(EmotionState.HAPPY, 100L);
        buffer.record(EmotionState.HAPPY, 200L);
        buffer.record(EmotionState.SAD, 300L);
        assertEquals(EmotionState.HAPPY, buffer.getDailyEmotionAverage(1000L));
    }
}
