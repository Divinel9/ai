package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class DailyLearningSummaryV2Test {
    @Test
    void testSummaryGenerated() {
        String summary = new DailyLearningSummaryV2().generateDailySummary(Map.of("mining", 3, "building", 1), 5, 24000L);

        assertTrue(summary.startsWith("learning:daily_v2:day=1"));
    }
}
