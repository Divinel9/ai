package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class QualityReportGeneratorTest {
    @Test
    void testReportGenerated() {
        String report = new QualityReportGenerator().generateReport(
            Map.of("combat", 0.80f, "build", 0.90f, "memory", 0.75f),
            List.of(new QualityAlert("memory", 0.75f, 0.85f, "warning", "quality:alert:metric=memory")),
            TrendDirection.STABLE
        );

        assertTrue(report.startsWith("quality:report:overall="));
        assertTrue(report.contains(":alerts=1:"));
        assertTrue(report.endsWith("trend=stable"));
    }
}
