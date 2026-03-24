package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingStatusReportTest {
    @Test
    void recommendsHarvestWhenMostCropsAreReady() {
        FarmingStatusReport report = new FarmingStatusReport();
        FarmingStatusReport.FarmReport line = report.report("wheat", 8, 10, true, false);
        assertEquals("harvest", line.action());
    }
}
