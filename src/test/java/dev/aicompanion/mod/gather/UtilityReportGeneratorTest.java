package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class UtilityReportGeneratorTest {
    @Test
    void testGenerateReport() {
        UtilityReportGenerator generator = new UtilityReportGenerator();
        assertEquals("utility:report:systems=2:status=utility.report.ok", generator.generateReport(Map.of("furnace", "ok", "chest", "ok")));
    }
}
