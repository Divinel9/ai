package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class QualityTrendAnalyzerTest {
    @Test
    void testImprovingTrend() {
        TrendDirection trend = new QualityTrendAnalyzer().analyzeTrend(
            List.of(0.40f, 0.48f, 0.55f, 0.63f, 0.72f, 0.80f)
        );

        assertEquals(TrendDirection.IMPROVING, trend);
    }
}
