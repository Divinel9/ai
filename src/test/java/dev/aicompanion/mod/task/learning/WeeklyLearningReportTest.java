package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class WeeklyLearningReportTest {
    @Test
    void testWeeklyReportGenerated() {
        String report = new WeeklyLearningReport().generateWeeklyReport(
            List.of("learning:daily_v2:day=1", "learning:daily_v2:day=2"),
            Map.of("mining", 7, "building", 4)
        );

        assertTrue(report.startsWith("learning:weekly:days=2"));
    }
}
