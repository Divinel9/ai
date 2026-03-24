package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingAdvancedAutomationSuiteTest {
    @Test
    void automationAndMonitoringHelpersStayStable() {
        assertEquals("farm:auto_harvester:crop=carrot:ripe=12:score=14:action=harvest", new FarmingAutoHarvester().emitCode("carrot", 12, 16, 0.9D, "rain", 11));
        assertEquals("farm:crop_health:crop=wheat:status=thriving:hydration=5:pests=1", new FarmingCropHealthMonitor().emitCode("wheat", 1.2D, 5, 12, 1));
        assertEquals("farm:weather:weather=rain:crop=potato:impact=1.15", new FarmingWeatherImpactAnalyzer().emitCode("rain", "potato"));
        assertEquals("farm:harvest_optimize:crop=carrot:ripe=20:score=21:priority=high", new FarmingHarvestOptimizer().emitCode("carrot", 20, 30, 1.0D, "clear"));
    }

    @Test
    void planningAndSpecialtyHelpersStayStable() {
        assertEquals("farm:crop_diversity:types=3:total=18:score=1.53", new FarmingCropDiversityTracker().emitCode(java.util.Map.of("wheat", 8, "carrot", 6, "potato", 4)));
        assertEquals("farm:season_calendar:season=summer:crop=potato:day=1", new FarmingSeasonalCalendar().emitCode(30000L, "potato"));
        assertEquals("farm:crop_value:crop=carrot:score=9.30:base=5", new FarmingCropValueRanker().emitCode("carrot", new FarmingCropValueRanker().scoreCrop("carrot", 4.0D, 3.0D, 5.0D, 6.0D)));
        assertEquals("farm:cocoa:jungle_logs=6:pods=9:accessible=true:action=harvest", new FarmingCocoaBeanController().emitCode(6, 9, true));
        assertEquals("farm:glow_berry:vines=7:berries=14:lit=true", new FarmingGlowBerryController().emitCode(7, 14, true));
    }
}
