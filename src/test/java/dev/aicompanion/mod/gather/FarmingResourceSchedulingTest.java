package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingResourceSchedulingTest {
    @Test
    void waterSourceOptimizerFindsCompactCoveragePlan() {
        FarmingWaterSourceOptimizer optimizer = new FarmingWaterSourceOptimizer();

        FarmingWaterSourceOptimizer.WaterPlan plan = optimizer.plan(9, 9, new BlockPos(0, 64, 0));

        assertEquals(1, plan.sources().size());
        assertEquals(81, plan.coveredFarmland());
        assertEquals("farm:water_plan:sources=1:covered=81:total=81", optimizer.emitCode(plan));
    }

    @Test
    void boneMealOptimizerPrefersBiggestGrowthSave() {
        FarmingBoneMealOptimizer optimizer = new FarmingBoneMealOptimizer();
        FarmingGrowthPredictor predictor = new FarmingGrowthPredictor();
        predictor.recordAverage("wheat", 4800L);
        predictor.recordAverage("potato", 4400L);

        BlockPos wheatPos = new BlockPos(1, 64, 1);
        BlockPos potatoPos = new BlockPos(2, 64, 2);
        FarmingBoneMealOptimizer.BoneMealPlan plan = optimizer.plan(
            Map.of(wheatPos, 1, potatoPos, 5),
            Map.of(wheatPos, 7, potatoPos, 7),
            Map.of(wheatPos, "wheat", potatoPos, "potato"),
            12,
            predictor
        );

        assertTrue(optimizer.shouldFertilize(1, 7, 12));
        assertEquals(wheatPos, plan.targetPos());
        assertEquals("wheat", plan.cropType());
        assertTrue(plan.savedTicks() > 0L);
        assertEquals(
            "farm:bonemeal_plan:crop=wheat:saved=" + plan.savedTicks() + ":score=" + plan.priorityScore(),
            optimizer.emitCode(plan)
        );
    }

    @Test
    void harvestCalendarBuildsStableAndAcceleratedWindows() {
        FarmingHarvestCalendar calendar = new FarmingHarvestCalendar();

        FarmingHarvestCalendar.HarvestWindow stableWindow = calendar.plan("wheat", 1000L, 5800L, true, false);
        FarmingHarvestCalendar.HarvestWindow acceleratedWindow = calendar.plan("wheat", 1000L, 5200L, true, true);

        assertEquals(5000L, stableWindow.startTick());
        assertEquals(5800L, stableWindow.idealTick());
        assertEquals("stable", stableWindow.mode());
        assertTrue(calendar.shouldReview(stableWindow, 6000L));
        assertEquals("accelerated", acceleratedWindow.mode());
        assertEquals("farm:harvest_window:crop=wheat:start=5000:ideal=5800:mode=stable", calendar.emitCode("wheat", stableWindow));
    }
}
