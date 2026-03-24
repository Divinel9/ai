package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingReportGeneratorTest {
    @Test
    void testGenerateReport() {
        FarmingReportGenerator generator = new FarmingReportGenerator();
        FarmingStatsCollector.FieldStats stats = new FarmingStatsCollector.FieldStats("field_a", 3, 42, 1200L);
        FarmingReportGenerator.FarmingReport report = generator.generateReport("field_a", stats, 88);

        assertEquals("farm.report.ok", report.status());
        assertEquals("farm:report:field=field_a:status=farm.report.ok", generator.generateReport("field_a"));
        assertEquals("farm:report:field=field_a:harvests=3:yield=42:efficiency=88:status=farm.report.ok", generator.emitCode(report));
    }
}
