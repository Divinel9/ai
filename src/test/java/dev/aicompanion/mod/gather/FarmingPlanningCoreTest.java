package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class FarmingPlanningCoreTest {
    @Test
    void soilQualityTracksBandModifierAndPreferredCrop() {
        FarmingSoilQualityAnalyzer analyzer = new FarmingSoilQualityAnalyzer();

        FarmingSoilQualityAnalyzer.SoilQualityReport report = analyzer.analyze(7, 12, true, true, "potato");

        assertEquals(100, report.score());
        assertEquals("rich", report.band());
        assertTrue(report.growthModifier() > 1.2D);
        assertEquals("potato", analyzer.preferredCrop("wheat", report));
        assertEquals("farm:soil_quality:crop=potato:band=rich:score=100", analyzer.emitCode("potato", report));
    }

    @Test
    void growthForecastRewardsHealthyFields() {
        FarmingGrowthPredictor predictor = new FarmingGrowthPredictor();
        predictor.recordAverage("potato", 4400L);

        long poorFieldTicks = predictor.predictRemainingTicks("potato", 2, 7, 7, false, 0.75D);
        long healthyFieldTicks = predictor.predictRemainingTicks("potato", 2, 7, 12, true, 1.25D);
        FarmingGrowthPredictor.GrowthForecast forecast = predictor.forecast("potato", 100L, 300L, 6, 7, 12, true, 1.25D);

        assertTrue(healthyFieldTicks < poorFieldTicks);
        assertEquals("near_mature", forecast.stageBand());
        assertTrue(forecast.remainingTicks() > 0L);
        assertEquals(
            "farm:growth_forecast:crop=potato:remaining=" + forecast.remainingTicks() + ":band=near_mature",
            predictor.emitForecast("potato", forecast)
        );
    }

    @Test
    void rotationBreaksMonocultureWhenSoilAndCycleFavorAnotherCrop() {
        FarmingCropRotation rotation = new FarmingCropRotation();
        FarmingSoilQualityAnalyzer analyzer = new FarmingSoilQualityAnalyzer();

        rotation.recordHarvest("field:north", "wheat");
        rotation.recordHarvest("field:north", "wheat");
        rotation.recordHarvest("field:north", "wheat");

        FarmingSoilQualityAnalyzer.SoilQualityReport soilReport = analyzer.analyze(7, 12, true, true, "wheat");
        FarmingCropRotation.RotationPlan plan = rotation.plan(
            "field:north",
            "wheat",
            soilReport,
            Map.of(
                "wheat", 5600L,
                "carrot", 4700L,
                "potato", 4300L,
                "beetroot", 5100L
            ),
            1000L
        );

        assertEquals("potato", plan.cropType());
        assertEquals("rotation_break", plan.reason());
        assertEquals(3, plan.repeatedCount());
        assertEquals("farm:rotation_plan:crop=potato:reason=rotation_break:score=60", rotation.emitCode(plan));
    }
}
