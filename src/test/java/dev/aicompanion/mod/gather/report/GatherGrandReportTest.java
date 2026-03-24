package dev.aicompanion.mod.gather.report;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class GatherGrandReportTest {
    @Test
    void aggregatesSessionsIntoGrandReport() {
        String report = GatherGrandReport.generateGrandReport(List.of(
            new GatherGrandReport.GatherSession("iron", 10, 100, 1200L),
            new GatherGrandReport.GatherSession("diamond", 5, 500, 1200L),
            new GatherGrandReport.GatherSession("wood", 20, 100, 1200L),
            new GatherGrandReport.GatherSession("food", 15, 75, 1200L),
            new GatherGrandReport.GatherSession("kelp", 8, 40, 1200L)
        ));

        assertTrue(report.contains("sessions=5"));
        assertTrue(report.contains("best=diamond"));
        assertTrue(report.contains("items=58"));
    }
}
