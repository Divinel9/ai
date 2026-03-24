package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingStatsCollectorTest {
    @Test
    void testCollectFieldStats() {
        FarmingStatsCollector collector = new FarmingStatsCollector();

        collector.recordFieldHarvest("field_a", 12, 2000L);
        collector.recordFieldHarvest("field_a", 8, 4000L);

        FarmingStatsCollector.FieldStats stats = collector.collectFieldStats("field_a");
        assertEquals(2, stats.harvestCount());
        assertEquals(20, stats.totalYield());
        assertEquals(3000L, stats.averageGrowthTicks());
    }
}
