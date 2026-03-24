package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class SeasonalBehaviorSimulatorTest {

    @Test
    void seasonDetectionRotatesAcrossWorldAge() {
        assertEquals("season.spring", SeasonalBehaviorSimulator.detectSeason("plains", 0L));
        assertEquals("season.summer", SeasonalBehaviorSimulator.detectSeason("plains", 168000L));
        assertEquals("season.autumn", SeasonalBehaviorSimulator.detectSeason("plains", 336000L));
        assertEquals("season.winter", SeasonalBehaviorSimulator.detectSeason("plains", 504000L));
    }

    @Test
    void seasonalBehaviorMatchesSeasonCode() {
        assertEquals("behavior.farm", SeasonalBehaviorSimulator.getSeasonalBehavior("season.spring"));
        assertEquals("behavior.build", SeasonalBehaviorSimulator.getSeasonalBehavior("season.summer"));
        assertEquals("behavior.harvest", SeasonalBehaviorSimulator.getSeasonalBehavior("season.autumn"));
        assertEquals("behavior.indoor", SeasonalBehaviorSimulator.getSeasonalBehavior("season.winter"));
    }
}
