package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.memory.PointOfInterestMemory;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingTaskControllerPhase40Test {
    @Test
    void growthTrackingUsesRollingAverageAndOutcomeKey() {
        FarmingTaskController controller = new FarmingTaskController(new InventoryController());
        controller.recordPlantedTick("wheat", 1000L);
        controller.recordHarvestTick("wheat", 7000L, null);

        Deque<Long> history = new ArrayDeque<>(List.of(3000L, 3500L, 4000L, 3000L, 3500L));
        assertEquals(3400L, FarmingTaskController.computeAverageGrowthDuration(history));
        assertEquals("farm_growth_carrot", FarmingTaskController.growthRecordOutcomeKey("carrot"));
        assertEquals(1457L, FarmingTaskController.predictTicksToMature("wheat", 4, 7, Map.of("wheat", history), 3000L));
    }

    @Test
    void farmRotationSeedShortageAndEfficiencyHelpersStayStable() {
        FarmingTaskController controller = new FarmingTaskController(new InventoryController());
        List<PointOfInterestMemory> pois = List.of(
            new PointOfInterestMemory("farm", "a", new BlockPos(0, 64, 0), 0L, 10L, 1),
            new PointOfInterestMemory("farm", "b", new BlockPos(10, 64, 10), 0L, 20L, 1),
            new PointOfInterestMemory("farm", "c", new BlockPos(20, 64, 20), 0L, 30L, 1)
        );

        assertEquals(new BlockPos(0, 64, 0), controller.selectNextFarmPoi(pois));
        assertEquals(1, FarmingTaskController.nextFarmPoiIndex(0, 3));
        assertEquals(0, FarmingTaskController.nextFarmPoiIndex(2, 3));
        assertTrue(FarmingTaskController.shouldRotateFarm("harvest_ripe", true));
        assertEquals("plant_crops", FarmingTaskController.autoChainAction("harvest_ripe", true, false));
        assertEquals("farm:chain:harvest_ripe_to_plant_crops", FarmingTaskController.farmChainStatusCode("harvest_ripe", "plant_crops"));
        assertEquals("farm:seed_shortage:wheat:7", FarmingTaskController.seedShortageStatusCode("wheat", 7));
        assertTrue(FarmingTaskController.hasSeedShortage(10, 3));
        assertEquals(62, FarmingTaskController.addYield(50, 12));
        controller.recordPlantEvent("wheat");
        controller.recordPlantEvent("wheat");
        controller.recordYield("wheat", 17, null);
        assertEquals(85, FarmingTaskController.computeEfficiency(85, 100));
        assertEquals("farm:efficiency:carrot=60:wheat=85", FarmingTaskController.efficiencyStatusCode(
            Map.of("wheat", 85, "carrot", 60),
            Map.of("wheat", 100, "carrot", 100)
        ));
    }

    @Test
    void farmBoundsDiversifyAndAnomalyHelpersCoverFieldScanning() {
        Deque<String> harvestHistory = new ArrayDeque<>(List.of("wheat", "wheat", "wheat"));
        Set<BlockPos> farmland = Set.of(
            new BlockPos(0, 64, 0),
            new BlockPos(1, 64, 0),
            new BlockPos(2, 64, 0),
            new BlockPos(0, 64, 1),
            new BlockPos(1, 64, 1),
            new BlockPos(2, 64, 1),
            new BlockPos(0, 64, 2),
            new BlockPos(1, 64, 2),
            new BlockPos(2, 64, 2)
        );
        BlockPos[] bounds = FarmingTaskController.computeFarmBounds(farmland);

        assertTrue(FarmingTaskController.needsDiversification(harvestHistory, 3));
        assertEquals("carrot", FarmingTaskController.pickDiverseCrop(harvestHistory, List.of("wheat", "carrot", "potato")));
        assertArrayEquals(new BlockPos[] {new BlockPos(0, 64, 0), new BlockPos(2, 64, 2)}, bounds);
        assertTrue(FarmingTaskController.isBorderFarmland(new BlockPos(0, 64, 0), farmland));
        assertFalse(FarmingTaskController.isBorderFarmland(new BlockPos(1, 64, 1), farmland));
        assertEquals("farm:bounds:0,0:2,2", FarmingTaskController.farmBoundsStatusCode(bounds[0], bounds[1]));
        assertTrue(FarmingTaskController.isAnomalousBlockOnFarmland("tall_grass"));
        assertEquals(2, FarmingTaskController.countAnomalousBlocks(Map.of(
            new BlockPos(0, 64, 0), "tall_grass",
            new BlockPos(1, 64, 0), "wheat",
            new BlockPos(2, 64, 0), "dandelion"
        )));
        assertEquals("farm:anomaly:tall_grass:3", FarmingTaskController.farmAnomalyStatusCode("tall_grass", 3));
    }

    @Test
    void nearestCropEmeraldCycleAndNightSuspendContractsHold() {
        List<BlockPos> mature = List.of(new BlockPos(10, 64, 0), new BlockPos(2, 64, 0), new BlockPos(5, 64, 0));

        assertEquals("small", FarmingTaskController.classifyFarmSize(10));
        assertEquals("medium", FarmingTaskController.classifyFarmSize(30));
        assertEquals("large", FarmingTaskController.classifyFarmSize(80));
        assertEquals(new BlockPos(2, 64, 0), FarmingTaskController.selectNearestMatureCrop(mature, new BlockPos(0, 64, 0)));
        assertNull(FarmingTaskController.selectNearestMatureCrop(List.of(), new BlockPos(0, 64, 0)));
        assertTrue(FarmingTaskController.shouldUseBoneMeal(true, true, false));
        assertFalse(FarmingTaskController.shouldUseBoneMeal(true, true, true));
        assertEquals("farm:emerald_cycle:ready:32", FarmingTaskController.emeraldCycleStatusCode(32));
        assertTrue(FarmingTaskController.shouldStartEmeraldCycle(32, 10, true));
        assertEquals("trading", FarmingTaskController.emeraldCyclePhase(false, true));
        assertTrue(FarmingTaskController.shouldSuspendForNight(true, "harvest_ripe"));
        assertFalse(FarmingTaskController.shouldSuspendForNight(false, "harvest_ripe"));
        assertEquals("farm:suspended:night", FarmingTaskController.nightSuspendStatusCode());
    }
}
