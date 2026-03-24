package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ResponseQualityScorerTest {
    @Test
    void testFastRelevantHighScore() {
        float score = new ResponseQualityScorer().scoreResponse("task:success", 5L, true);

        assertTrue(score > 0.9f);
    }
}
