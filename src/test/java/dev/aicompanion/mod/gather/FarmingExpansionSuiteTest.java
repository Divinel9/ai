package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingExpansionSuiteTest {
    @Test
    void seedLayoutAndIrrigationPlanningStayStable() {
        FarmingSeedSelector seedSelector = new FarmingSeedSelector();
        FarmingFieldLayout fieldLayout = new FarmingFieldLayout();
        FarmingIrrigationPlanner irrigationPlanner = new FarmingIrrigationPlanner();

        FarmingSeedSelector.SeedPlan seedPlan = seedSelector.select(
            Map.of("wheat_seeds", 8, "carrot", 12, "potato", 4, "beetroot_seeds", 2),
            Map.of("bread", 2, "carrot", 1),
            "wheat",
            12,
            7,
            true
        );
        assertEquals("farm:seed_select:crop=potato:score=91:growth=2538:reason=soil_fit", seedSelector.emitCode(seedPlan));

        FarmingFieldLayout.LayoutPlan layoutPlan = fieldLayout.plan(45);
        assertEquals("farm:field_layout:width=7:depth=7:walkways=1:water=1", fieldLayout.emitCode(layoutPlan));

        FarmingIrrigationPlanner.IrrigationPlan irrigationPlan = irrigationPlanner.plan(
            Set.of(new BlockPos(0, 64, 0), new BlockPos(8, 64, 0), new BlockPos(16, 64, 0)),
            Set.of(new BlockPos(0, 64, 1))
        );
        assertEquals("farm:irrigation_plan:dry=0:water=1:placements=1:hydrated=3", irrigationPlanner.emitCode(irrigationPlan));
    }

    @Test
    void pestHarvestSeasonStorageAndToolPlanningStayStable() {
        FarmingPestControl pestControl = new FarmingPestControl();
        FarmingHarvestEstimator harvestEstimator = new FarmingHarvestEstimator();
        FarmingSeasonalPlanner seasonalPlanner = new FarmingSeasonalPlanner();
        FarmingStorageManager storageManager = new FarmingStorageManager();
        FarmingToolSelector toolSelector = new FarmingToolSelector();

        assertEquals("farm:pest_control:threat=high:pressure=67:patrol=true", pestControl.emitCode(pestControl.plan(2, 1, 4)));
        assertEquals("farm:harvest_estimate:crop=potato:yield=38:remaining=471:ripe=86", harvestEstimator.emitCode("potato", harvestEstimator.estimate("potato", 14, 1.0D, 6, 7, 12, true)));
        assertEquals("farm:season_plan:season=autumn:crop=carrot:mode=trade_cycle", seasonalPlanner.emitCode(seasonalPlanner.plan(52000L, "wheat", false, true)));
        assertEquals("farm:storage_manager:crop=wheat:count=144:destination=trade", storageManager.emitCode(storageManager.plan("wheat", 144)));
        assertEquals("farm:tool_select:item=iron_hoe@19:durability=19:efficiency=0.80:replace=true", toolSelector.emitCode(toolSelector.select("till_farmland", List.of("iron_hoe@19", "bucket@80", "wood_hoe@90"))));
    }

    @Test
    void specialtyFarmingControllersStayStable() {
        assertEquals("farm:sugar_cane:water_edges=3:stacked=12:reserve=24", new FarmingSugarCaneController().emitCode(12, 3, 24));
        assertEquals("farm:pumpkin:harvest:stems=5:pumpkins=4:mode=controller", new FarmingPumpkinMelonController().emitCode("pumpkin", 5, 4));
        assertEquals("farm:melon:controller:stems=6:harvest=7", new FarmingPumpkinMelonController().emitCode("melon", 6, 7));
        assertEquals("farm:nether_wart:soulsand=8:wart=27:reserve=12", new FarmingNetherWartController().emitCode(8, 27, 12));
        assertEquals("farm:bamboo:stalks=20:scaffolding_need=8", new FarmingBambooController().emitCode(20, 8));
        assertEquals("farm:mushroom:type=brown:clusters=6:dark=3", new FarmingMushroomController().emitCode("brown", 6, 3));
        assertEquals("farm:cactus:stacks=9:sand=9:spacing=true", new FarmingCactusController().emitCode(9, 9, true));
        assertEquals("farm:tree:type=spruce:saplings=12:logs=48:spacing=4", new FarmingTreeFarm().emitCode("spruce", 12, 48, 4));
        assertEquals("farm:flower:type=poppy:beds=5:bees=3", new FarmingFlowerGarden().emitCode("poppy", 5, 3));
        assertEquals("farm:kelp:water_depth=9:harvest=32:storage=2", new FarmingKelpController().emitCode(9, 32, 2));
        assertEquals("farm:berry:berries=14:bushes=6:fox_risk=true", new FarmingBerryController().emitCode(14, 6, true));
    }

    @Test
    void estimatesRemainReasonable() {
        FarmingHarvestEstimator harvestEstimator = new FarmingHarvestEstimator();
        FarmingHarvestEstimator.HarvestEstimate estimate = harvestEstimator.estimate("wheat", 20, 0.9D, 3, 7, 10, false);

        assertTrue(estimate.yield() > 0);
        assertTrue(estimate.remainingTicks() > 0L);
        assertTrue(estimate.ripePercent() >= 0);
    }
}
