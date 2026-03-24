package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingHarvestTimingOptimizerTest {
    @Test
    void testCalculateOptimalHarvestTime() {
        FarmingHarvestTimingOptimizer optimizer = new FarmingHarvestTimingOptimizer();

        assertEquals(20400L, optimizer.calculateOptimalHarvestTime("wheat", 0L, 0L));
        assertEquals(22000L, optimizer.calculateOptimalHarvestTime("potato", 0L, 21000L));
        assertEquals(18000L, optimizer.calculateOptimalHarvestTime("beetroot", 0L, 1000L));
    }
}
