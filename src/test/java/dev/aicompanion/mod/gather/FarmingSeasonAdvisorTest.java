package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingSeasonAdvisorTest {
    @Test
    void testSelectSeasonalCrop() {
        FarmingSeasonAdvisor advisor = new FarmingSeasonAdvisor();

        assertEquals("wheat", advisor.selectSeasonalCrop(0L, "plains"));
        assertEquals("carrot", advisor.selectSeasonalCrop(FarmingSeasonAdvisor.SEASON_TICKS, "plains"));
        assertEquals("potato", advisor.selectSeasonalCrop(FarmingSeasonAdvisor.SEASON_TICKS * 2L, "forest"));
        assertEquals("beetroot", advisor.selectSeasonalCrop(FarmingSeasonAdvisor.SEASON_TICKS * 3L, "snowy_plains"));
    }
}
