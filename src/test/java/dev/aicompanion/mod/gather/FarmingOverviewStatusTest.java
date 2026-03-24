package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class FarmingOverviewStatusTest {
    @Test
    void testGenerateOverview() {
        FarmingOverviewStatus overview = new FarmingOverviewStatus();
        overview.registerFieldSnapshot("alpha", 81, 12, 0);
        overview.registerFieldSnapshot("beta", 45, 4, 1);

        FarmingOverviewStatus.Overview result = overview.generateOverview(List.of("alpha", "beta"));

        assertEquals("farm.status.needs_attention", result.statusCode());
        assertEquals(2, result.fieldCount());
        assertEquals(126, result.totalArea());
        assertEquals(16, result.harvestWaiting());
        assertEquals(1, result.securityIssues());
    }
}
