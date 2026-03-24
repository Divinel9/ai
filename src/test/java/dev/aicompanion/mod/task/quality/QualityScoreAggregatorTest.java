package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class QualityScoreAggregatorTest {
    @Test
    void testWeightedAverage() {
        float score = new QualityScoreAggregator().aggregateScore(
            Map.of("quality", 0.8f, "safety", 0.9f, "speed", 0.7f),
            Map.of("quality", 2.0f, "safety", 1.0f, "speed", 1.0f)
        );

        assertEquals(0.8f, score, 0.0001f);
    }
}
