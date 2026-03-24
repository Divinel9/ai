package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingPhase48Test {
    @Test
    void fieldExpansionAndWaterReachStayBounded() {
        AutoFieldExpander expander = new AutoFieldExpander();
        List<BlockPos> expansion = expander.planExpansion(BlockPos.ORIGIN, 5, 7);

        assertEquals(24, expansion.size());
        assertFalse(expander.needsWater(new BlockPos(4, 0, 4), List.of(BlockPos.ORIGIN)));
        assertTrue(expander.needsWater(new BlockPos(9, 0, 9), List.of(BlockPos.ORIGIN)));
    }

    @Test
    void rotationHarvestCalendarAndSelectionHelpersWorkTogether() {
        CropRotationScheduler rotation = new CropRotationScheduler();
        HarvestCalendar calendar = new HarvestCalendar();
        CropSelectionAI selectionAI = new CropSelectionAI();

        assertEquals("potato", rotation.getNextCrop("wheat"));
        assertEquals("wheat", rotation.getNextCrop("fallow"));
        assertTrue(rotation.isFallow("fallow"));
        assertEquals(4800L, calendar.predictHarvest("wheat", 0L, 1.0D));
        assertEquals(9600L, calendar.predictHarvest("wheat", 0L, 0.5D));
        assertTrue(calendar.isReadyToHarvest("wheat", 0L, 5000L, 1.0D));
        assertEquals("wheat", selectionAI.recommend(Map.of("bread", 5), false));
        assertEquals("carrot", selectionAI.recommend(Map.of("bread", 30), true));
    }

    @Test
    void efficiencyDashboardAndControllerStatusesRemainStable() {
        FarmEfficiencyDashboard dashboard = new FarmEfficiencyDashboard();
        dashboard.recordHarvest("wheat", 10, 0L);
        dashboard.recordHarvest("potato", 5, 36000L);
        FarmEfficiencyDashboard.FarmStats stats = dashboard.getEfficiency();

        assertEquals("wheat", stats.topCrop());
        assertEquals("farming:efficiency:rate=30:top_crop=wheat", dashboard.toStatusCode(stats));
        assertEquals("farming:expand:blocks=24", FarmingTaskController.farmExpansionStatusCode(24));
        assertEquals("farming:rotation:next=carrot", FarmingTaskController.farmRotationStatusCode("carrot"));
        assertEquals("farming:selection:crop=potato", FarmingTaskController.cropSelectionStatusCode("potato"));
    }

    @Test
    void emergencyExpansionAndCelebrationHelpersStayStable() {
        FarmEmergencyHandler emergencyHandler = new FarmEmergencyHandler();
        FarmExpansionPlanner expansionPlanner = new FarmExpansionPlanner();
        HarvestCelebration celebration = new HarvestCelebration();

        assertEquals(FarmEmergencyHandler.EmergencyLevel.HIGH, emergencyHandler.detectEmergency("mob_trampling"));
        assertEquals(FarmEmergencyHandler.EmergencyLevel.MEDIUM, emergencyHandler.detectEmergency("water_overflow"));
        assertTrue(emergencyHandler.shouldStopFarming(FarmEmergencyHandler.EmergencyLevel.HIGH));
        assertEquals("farming:emergency:type=water_overflow:level=medium", emergencyHandler.emitEmergencyCode("water_overflow", FarmEmergencyHandler.EmergencyLevel.MEDIUM));

        FarmExpansionPlanner.ExpansionPlan plan = expansionPlanner.planExpansion(10, 20);
        assertEquals(5, plan.additionalBlocks());
        assertTrue(plan.estimatedCost() > 0);
        assertEquals("farming:expansion:blocks=5:water=1:cost=8", expansionPlanner.emitPlanCode(plan));

        assertTrue(celebration.checkCelebration(100));
        assertEquals(500, celebration.getMilestone(550));
        assertEquals("farm:celebration:yield=550:crop=crop", celebration.emitCelebrationCode(550));
    }
}
