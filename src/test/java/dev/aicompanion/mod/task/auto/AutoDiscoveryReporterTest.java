package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AutoDiscoveryReporterTest {
    @Test
    void testVillageDiscoveryReported() {
        AutoDiscoveryReporter reporter = new AutoDiscoveryReporter();

        String report = reporter.generateReport(AutoDiscoveryReporter.DiscoveryType.VILLAGE, BlockPos.ORIGIN, 0L).orElseThrow();

        assertEquals("discovery:village:x=0:y=0:z=0", report);
        assertTrue(reporter.generateReport(AutoDiscoveryReporter.DiscoveryType.VILLAGE, BlockPos.ORIGIN, 10L).isEmpty());
        reporter.rememberOfflineEvent("danger@0,64,0");
        assertEquals(2, reporter.offlineSummary().size());
        assertTrue(reporter.generateLoginGreeting("alex", 100L).orElseThrow().contains("owner=alex"));
    }
}
