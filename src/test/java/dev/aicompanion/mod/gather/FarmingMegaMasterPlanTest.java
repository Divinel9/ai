package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class FarmingMegaMasterPlanTest {
    @Test
    void growthTrackingAndAverageStayStable() {
        ArrayDeque<Long> history = new ArrayDeque<>(List.of(80L, 100L, 120L));

        assertEquals(100L, FarmingTaskController.computeAverageGrowthDuration(history));
    }

    @Test
    void fieldBoundsAndBoundaryDetectionStayStable() {
        Set<BlockPos> farmland = Set.of(
            new BlockPos(0, 64, 0),
            new BlockPos(1, 64, 0),
            new BlockPos(0, 64, 1),
            new BlockPos(1, 64, 1)
        );

        BlockPos[] bounds = FarmingTaskController.computeFarmBounds(farmland);
        assertEquals(new BlockPos(0, 64, 0), bounds[0]);
        assertEquals(new BlockPos(1, 64, 1), bounds[1]);
        assertEquals(4, FarmingTaskController.detectBoundary(farmland).size());
    }

    @Test
    void fieldManagerBoneMealAndReplantSignalsStayStable() {
        FarmingFieldManager fieldManager = new FarmingFieldManager();
        FarmingBoneMealController boneMealController = new FarmingBoneMealController();
        AutoReplantController replantController = new AutoReplantController();
        FarmingTaskController.FieldBounds field = new FarmingTaskController.FieldBounds(new BlockPos(0, 64, 0), new BlockPos(2, 64, 2), 9);

        fieldManager.registerField(field, "wheat");
        fieldManager.markHarvest(field, 120L);
        assertTrue(fieldManager.getNextHarvestField().isPresent());

        assertFalse(boneMealController.canUseBoneMeal(4));
        assertEquals("farm:bonemeal:crop=wheat:pos=1,64,1", boneMealController.emitCode("wheat", new BlockPos(1, 64, 1)));

        assertEquals("farm:replant:no_seeds:crop=wheat", replantController.noSeedsCode("wheat"));
    }

    @Test
    void growthSeedStatsDiversityAndPathHelpersStayStable() {
        FarmingGrowthPredictor growthPredictor = new FarmingGrowthPredictor();
        FarmingSeedManager seedManager = new FarmingSeedManager();
        FarmingStatsCollector statsCollector = new FarmingStatsCollector();
        FarmingCropDiversifier diversifier = new FarmingCropDiversifier();
        FarmingPathOptimizer pathOptimizer = new FarmingPathOptimizer();

        growthPredictor.recordAverage("wheat", 120L);
        assertEquals(220L, growthPredictor.predictHarvestTime("wheat", 100L));
        assertEquals("farm:predict:crop=wheat:harvest_at=220", growthPredictor.emitCode("wheat", 220L));

        assertEquals(FarmingSeedManager.SeedLevel.CRITICAL, seedManager.assess(3));
        assertEquals("farm:seed_low:type=wheat:remaining=7", seedManager.emitCode("wheat", 7));

        statsCollector.recordHarvest("wheat", 4);
        statsCollector.recordHarvest("wheat", 6);
        assertEquals(5.0F, statsCollector.getYieldPerHarvest("wheat"));
        assertEquals("farm:stats:crop=wheat:avg_yield=5.0:total=10", statsCollector.emitCode("wheat"));

        diversifier.recordCrop("wheat");
        diversifier.recordCrop("carrot");
        assertTrue(diversifier.getDiversityScore() < FarmingCropDiversifier.DIVERSITY_TARGET);
        assertEquals("potato", diversifier.suggestCrop());

        List<BlockPos> path = pathOptimizer.optimizePath(
            new FarmingTaskController.FieldBounds(new BlockPos(0, 64, 0), new BlockPos(1, 64, 1), 4),
            new BlockPos(0, 64, 0)
        );
        assertEquals(4, path.size());
        assertEquals(new BlockPos(0, 64, 0), path.getFirst());
    }

    @Test
    void irrigationFenceSeedBankFertilizerAndMultiLevelHelpersStayStable() {
        FarmingIrrigationChecker irrigationChecker = new FarmingIrrigationChecker();
        FarmingFenceChecker fenceChecker = new FarmingFenceChecker();
        FarmingSeedBank seedBank = new FarmingSeedBank();
        FarmingFertilizer fertilizer = new FarmingFertilizer();
        FarmingMultiLevelPlanner multiLevelPlanner = new FarmingMultiLevelPlanner();

        FarmingIrrigationChecker.IrrigationReport irrigationReport = irrigationChecker.inspect(
            Set.of(new BlockPos(0, 64, 0), new BlockPos(8, 64, 0)),
            Set.of(new BlockPos(0, 64, 0))
        );
        assertEquals(1, irrigationReport.dryBlocks());
        assertEquals("farm:irrigation:dry_blocks=1:water_needed=1", irrigationChecker.emitCode(irrigationReport));

        FarmingTaskController.FieldBounds field = new FarmingTaskController.FieldBounds(new BlockPos(0, 64, 0), new BlockPos(2, 64, 2), 9);
        int missingSides = fenceChecker.countMissingSides(field, Set.of(new BlockPos(0, 64, -1), new BlockPos(0, 64, 3)));
        assertTrue(missingSides > 0);
        assertEquals("farm:fence:missing_sides=" + missingSides, fenceChecker.emitCode(missingSides));

        assertEquals(40, seedBank.deposit("wheat_seeds", 40));
        assertEquals(12, seedBank.withdraw("wheat_seeds", 12));
        assertEquals("farm:seed_bank:type=wheat_seeds:stored=28", seedBank.emitCode("wheat_seeds"));

        assertTrue(fertilizer.shouldCompost("wheat", 16));
        assertEquals("farm:compost:input=wheat:bonemeal=2", fertilizer.emitCode("wheat", fertilizer.compost("wheat", 16)));

        FarmingMultiLevelPlanner.MultiLevelPlan multiLevelPlan = multiLevelPlanner.plan(16, 48);
        assertEquals(3, multiLevelPlan.floors());
        assertEquals("farm:multilevel:floors=3:total_area=48", multiLevelPlanner.emitCode(multiLevelPlan));
    }

    @Test
    void emeraldGrowthWeedSoilAndHarvestSortingHelpersStayStable() {
        FarmingEmeraldCycle emeraldCycle = new FarmingEmeraldCycle();
        FarmingWeedRemover weedRemover = new FarmingWeedRemover();
        FarmingSoilAnalyzer soilAnalyzer = new FarmingSoilAnalyzer();
        FarmingHarvestSorter harvestSorter = new FarmingHarvestSorter();

        assertEquals("wheat", emeraldCycle.selectBestCrop());
        assertEquals(2, emeraldCycle.emeraldsPerStack("wheat"));
        assertEquals("farm:emerald_cycle:crop=wheat:emeralds_per_stack=2", emeraldCycle.emitCode("wheat"));

        int weedCount = weedRemover.countWeeds(Map.of(
            new FarmingWeedRemover.BlockPosKey(0, 64, 0), "block.minecraft.tall_grass",
            new FarmingWeedRemover.BlockPosKey(1, 64, 0), "block.minecraft.wheat"
        ));
        assertEquals(1, weedCount);
        assertEquals("farm:weed_removed:count=1", weedRemover.emitCode(1));

        assertEquals("farm:soil:quality=42", soilAnalyzer.emitCode(42));

        assertEquals(FarmingHarvestSorter.HarvestCategory.SEED, harvestSorter.sort(new ItemStack(Items.WHEAT_SEEDS)));
        assertEquals(FarmingHarvestSorter.HarvestCategory.TRADE, harvestSorter.sort(new ItemStack(Items.WHEAT)));
        assertEquals("farm:harvest_sort:category=trade", harvestSorter.emitCode(FarmingHarvestSorter.HarvestCategory.TRADE));
    }

    @Test
    void maturitySeasonYieldPriorityAndFieldCreationHelpersStayStable() {
        FarmingMaturityMap maturityMap = new FarmingMaturityMap();
        FarmingSeasonAdvisor seasonAdvisor = new FarmingSeasonAdvisor();
        FarmingYieldPredictor yieldPredictor = new FarmingYieldPredictor();
        FarmingFieldPrioritizer prioritizer = new FarmingFieldPrioritizer();
        FarmingFieldCreator fieldCreator = new FarmingFieldCreator();

        FarmingTaskController.FieldBounds nearField = new FarmingTaskController.FieldBounds(new BlockPos(0, 64, 0), new BlockPos(2, 64, 2), 9);
        FarmingTaskController.FieldBounds farField = new FarmingTaskController.FieldBounds(new BlockPos(20, 64, 20), new BlockPos(24, 64, 24), 25);

        assertEquals("farm:maturity:field=0,0-2,2:mature=2:total=9", maturityMap.emitCode(nearField, 2, 9));
        assertEquals("potato", seasonAdvisor.recommendCrop("minecraft:plains", "rain"));
        assertEquals("farm:season:crop=potato:weather=rain", seasonAdvisor.emitCode("potato", "rain"));
        assertEquals(16, yieldPredictor.predictYield(nearField, "wheat"));
        assertEquals("farm:yield_predict:crop=wheat:count=16", yieldPredictor.emitCode("wheat", 16));

        List<FarmingTaskController.FieldBounds> prioritized = prioritizer.prioritize(List.of(farField, nearField), new BlockPos(0, 64, 0));
        assertEquals(farField, prioritized.getFirst());

        assertEquals(
            "farm:field_created:size=9x9:crop=wheat",
            fieldCreator.emitCode(FarmingFieldCreator.DEFAULT_FIELD_WIDTH, FarmingFieldCreator.DEFAULT_FIELD_DEPTH, "wheat")
        );
    }

    @Test
    void damageRepairCelebrationReportAndPriceHelpersStayStable() {
        FarmingDamageDetector damageDetector = new FarmingDamageDetector();
        FarmingFieldRepair fieldRepair = new FarmingFieldRepair();
        HarvestCelebration celebration = new HarvestCelebration();
        FarmReportGenerator farmReportGenerator = new FarmReportGenerator();
        FarmingTradePrice farmingTradePrice = new FarmingTradePrice();

        FarmingDamageDetector.DamageReport report = new FarmingDamageDetector.DamageReport(FarmingDamageDetector.TYPE_CROP, 3);
        assertEquals("farm:damage:type=crop_destroyed:affected=3", damageDetector.emitCode(report));
        assertEquals("farm:repair:blocks=3:seeds=3", fieldRepair.emitCode(fieldRepair.plan(report, "wheat")));

        assertTrue(celebration.checkCelebration(64));
        assertEquals("farm:celebration:yield=128:crop=wheat", celebration.emitCelebrationCode(128, "wheat"));

        FarmingTaskController.FieldBounds field = new FarmingTaskController.FieldBounds(new BlockPos(0, 64, 0), new BlockPos(2, 64, 2), 9);
        FarmReportGenerator.FarmingReport farmingReport = farmReportGenerator.generateFarming(
            List.of(new FarmingFieldManager.ManagedField(field, "wheat", 120L)),
            42,
            17
        );
        assertEquals("farm:report:fields=1:crops=1:total_yield=42", farmReportGenerator.toFarmingStatusCode(farmingReport));

        assertTrue(farmingTradePrice.getPrice("wheat").isPresent());
        assertEquals("farm:price:crop=wheat:items=20:emeralds=1", farmingTradePrice.emitCode("wheat", farmingTradePrice.getPrice("wheat").orElseThrow()));
    }

    @Test
    void layoutNightSeedTradeRiskAndLightingHelpersStayStable() {
        FarmingLayoutOptimizer layoutOptimizer = new FarmingLayoutOptimizer();
        FarmingNightPolicy nightPolicy = new FarmingNightPolicy();
        FarmingSeedTradeStrategy seedTradeStrategy = new FarmingSeedTradeStrategy();
        FarmingCropRiskDetector cropRiskDetector = new FarmingCropRiskDetector();
        FarmingLightManager lightManager = new FarmingLightManager();

        FarmingLayoutOptimizer.FieldLayout layout = layoutOptimizer.calculateOptimalLayout(9, 9);
        assertEquals(1, layout.waterSpots().size());
        assertEquals("farm:layout:width=9:depth=9:water_spots=1", layoutOptimizer.emitCode(layout));

        assertEquals("farm:night_policy:safe", nightPolicy.emitCode(true));

        FarmingSeedTradeStrategy.SeedTradePlan seedTradePlan = seedTradeStrategy.plan(
            "wheat",
            4,
            Map.of("carrot", 32, "wheat_seeds", 1)
        );
        assertEquals("farm:seed_trade:give=carrot_seeds:8:get=wheat_seeds:4", seedTradeStrategy.emitCode(seedTradePlan));

        FarmingTaskController.FieldBounds field = new FarmingTaskController.FieldBounds(new BlockPos(0, 64, 0), new BlockPos(2, 64, 2), 9);
        assertEquals("farm:crop_risk:type=lava:field=0,0-2,2", cropRiskDetector.emitCode("lava", field));

        FarmingLightManager.LightingReport lightingReport = new FarmingLightManager.LightingReport(10, 2);
        assertEquals("farm:lighting:dark_spots=10:torches_needed=2", lightManager.emitCode(lightingReport));
    }

    @Test
    void cropSpecialistsStayStable() {
        WheatFarmingSpecialist wheat = new WheatFarmingSpecialist();
        PotatoFarmingSpecialist potato = new PotatoFarmingSpecialist();
        CarrotFarmingSpecialist carrot = new CarrotFarmingSpecialist();
        BeetrootFarmingSpecialist beetroot = new BeetrootFarmingSpecialist();
        MelonFarmingSpecialist melon = new MelonFarmingSpecialist();
        PumpkinFarmingSpecialist pumpkin = new PumpkinFarmingSpecialist();
        SugarCaneFarmingSpecialist sugarCane = new SugarCaneFarmingSpecialist();
        CactusFarmingSpecialist cactus = new CactusFarmingSpecialist();
        CocoaFarmingSpecialist cocoa = new CocoaFarmingSpecialist();
        NetherWartFarmingSpecialist netherWart = new NetherWartFarmingSpecialist();

        assertEquals("farm:wheat:seed_cycle:reserve=24:emeralds=4", wheat.emitCode(24, 128, 2));
        assertEquals(1, potato.countPoisonousPotatoes(List.of(new ItemStack(Items.POISONOUS_POTATO))));
        assertEquals("farm:potato:poisonous=1", potato.emitCode(1));
        assertTrue(carrot.needsReserve(8));
        assertEquals("farm:carrot:feed_reserve=8", carrot.emitCode(8));
        assertEquals("farm:beetroot:seed_pressure=5", beetroot.emitCode(3, 8));
        assertEquals("farm:melon:harvest:stems=2:melons=9", melon.emitCode(2, 9));
        assertEquals("farm:pumpkin:harvest:stems=3:pumpkins=5", pumpkin.emitCode(3, 5));
        assertEquals("farm:sugar_cane:water_edges=4:stacked=7", sugarCane.emitCode(7, 4));
        assertEquals("farm:cactus:sand_bases=6:harvest=3", cactus.emitCode(6, 3));
        assertEquals("farm:cocoa:mature_pods=4:beans=12", cocoa.emitCode(4, 12));
        assertEquals("farm:nether_wart:soulsand=5:wart=9", netherWart.emitCode(5, 9));
    }

    @Test
    void plantingPatternRecoveryFlowStorageAndPatrolHelpersStayStable() {
        FarmingPlantingPattern plantingPattern = new FarmingPlantingPattern();
        FarmingSoilRecovery soilRecovery = new FarmingSoilRecovery();
        FarmingWaterFlowAnalyzer waterFlowAnalyzer = new FarmingWaterFlowAnalyzer();
        FarmingSurplusStorage surplusStorage = new FarmingSurplusStorage();
        FarmingPatrol farmingPatrol = new FarmingPatrol();

        FarmingTaskController.FieldBounds field = new FarmingTaskController.FieldBounds(new BlockPos(0, 64, 0), new BlockPos(2, 64, 2), 9);
        assertEquals(5, plantingPattern.getPattern("carrot", field).size());
        assertEquals("farm:pattern:crop=carrot:instructions=5", plantingPattern.emitCode("carrot", 5));

        assertEquals(1, soilRecovery.needsRecovery(Blocks.DIRT.getDefaultState()));
        assertEquals("farm:soil_recovery:retill=1", soilRecovery.emitCode(1));

        FarmingWaterFlowAnalyzer.FlowReport flowReport = waterFlowAnalyzer.analyze(9, 1);
        assertEquals("farm:water_flow:coverage=9:efficiency=100", waterFlowAnalyzer.emitCode(flowReport));

        assertTrue(surplusStorage.shouldStore(40));
        assertEquals("farm:stored:item=wheat:count=40:chest=1,64,1", surplusStorage.emitCode("wheat", 40, new BlockPos(1, 64, 1)));

        assertEquals("farm:patrol:fields_checked=3:issues=2", farmingPatrol.emitCode(farmingPatrol.summarize(3, 2)));
    }

    @Test
    void automationPipelinesStayStable() {
        FarmCreationPlantPipeline createPlant = new FarmCreationPlantPipeline();
        GrowthHarvestPipeline growthHarvest = new GrowthHarvestPipeline();
        HarvestStoragePipeline harvestStorage = new HarvestStoragePipeline();
        SurplusTradePipeline surplusTrade = new SurplusTradePipeline();
        SeedRestockPipeline seedRestock = new SeedRestockPipeline();

        assertEquals("farm:pipeline:create_plant:stage=prepare:retries=0", createPlant.emitCode(createPlant.stage(false, true), 0));
        assertEquals("farm:pipeline:growth_harvest:stage=monitor:eta=120", growthHarvest.emitCode(growthHarvest.stage(true, false), 120L));
        assertEquals("farm:pipeline:harvest_store:stage=store", harvestStorage.emitCode(harvestStorage.stage(true, true, false)));
        assertEquals("farm:pipeline:surplus_trade:crop=wheat:stage=trade", surplusTrade.emitCode("wheat", surplusTrade.stage(true, true)));
        assertEquals("farm:pipeline:seed_restock:crop=beetroot:stage=trade_buy:missing=5", seedRestock.emitCode("beetroot", seedRestock.stage(true, true), 5));
    }

    @Test
    void fieldEfficiencySecurityCompostWeatherAndManagerHelpersStayStable() {
        FarmingFieldComparator comparator = new FarmingFieldComparator();
        FarmingFieldRetirement retirement = new FarmingFieldRetirement();
        FarmingGrowthAccelerator accelerator = new FarmingGrowthAccelerator();
        FarmingSecuritySystem securitySystem = new FarmingSecuritySystem();
        FarmingCompostManager compostManager = new FarmingCompostManager();
        FarmingWeatherPrep weatherPrep = new FarmingWeatherPrep();
        FarmingAnimalProofing animalProofing = new FarmingAnimalProofing();
        FarmingJournal journal = new FarmingJournal();
        FarmingAreaOptimizer areaOptimizer = new FarmingAreaOptimizer();
        FarmingAIManager aiManager = new FarmingAIManager();

        FarmingTaskController.FieldBounds nearField = new FarmingTaskController.FieldBounds(new BlockPos(0, 64, 0), new BlockPos(2, 64, 2), 9);
        FarmingTaskController.FieldBounds farField = new FarmingTaskController.FieldBounds(new BlockPos(10, 64, 10), new BlockPos(14, 64, 14), 25);

        FarmingFieldComparator.ComparisonResult comparison = comparator.compare(nearField, 27, 1, farField, 10, 10);
        assertEquals("farm:field_compare:better=0,0:delta=11", comparator.emitCode(comparison));

        retirement.recordEfficiency(nearField, 0.2F);
        assertTrue(retirement.shouldRetire(nearField));
        assertEquals("farm:retire:field=0,0-2,2", retirement.emitCode(nearField));

        assertEquals("farm:accelerate:strategy=bonemeal:estimated_speedup=35", accelerator.emitCode(accelerator.plan(true, 0, 0)));
        assertEquals("farm:security:score=62", securitySystem.emitCode(securitySystem.getSecurityScore(nearField, 2, 4, true)));
        assertEquals("farm:compost:produced=2", compostManager.emitCode(compostManager.produce(4, 32)));
        assertEquals("farm:weather:mode=drought_prep:water_needed=3", weatherPrep.emitCode(weatherPrep.plan(false, 3)));
        assertEquals("farm:animal_proof:fenced=false:gated=true", animalProofing.emitCode(animalProofing.inspect(1, true)));

        journal.record(120L, "plant", "wheat");
        journal.record(240L, "harvest", "wheat");
        assertEquals("farm:journal:entries=2:last=harvest_wheat", journal.emitCode());

        assertEquals(48, areaOptimizer.calculateOptimalArea(6, 0.25F));
        assertEquals("farm:area:daily_demand=6:optimal=48", areaOptimizer.emitCode(6, 48));

        FarmingAIManager.ManagerDecision decision = aiManager.summarize(List.of("weather"), "farm:security:score=62", "farm:compost:produced=2");
        assertEquals("farm:manager:action=recycle:signals=3", aiManager.emitCode(decision));
    }

    @Test
    void specialAgricultureAndHealthHelpersStayStable() {
        MushroomFarmSystem mushroom = new MushroomFarmSystem();
        TreeFarmSystem tree = new TreeFarmSystem();
        FlowerFarmSystem flower = new FlowerFarmSystem();
        KelpFarmSystem kelp = new KelpFarmSystem();
        BambooFarmSystem bamboo = new BambooFarmSystem();
        BerryFarmSystem berry = new BerryFarmSystem();
        DripleafFarmSystem dripleaf = new DripleafFarmSystem();
        GlowBerryFarmSystem glowBerry = new GlowBerryFarmSystem();
        MossFarmSystem moss = new MossFarmSystem();
        FarmingSystemHealthCheck healthCheck = new FarmingSystemHealthCheck();

        assertEquals("farm:mushroom:dark=true:mycelium=true", mushroom.emitCode(mushroom.inspect(8, true)));
        assertEquals("farm:tree:saplings=6:logs=18", tree.emitCode(6, 18));
        assertEquals("farm:flower:varieties=4:dyeable=11", flower.emitCode(4, 11));
        assertEquals("farm:kelp:water_depth=5:harvest=12", kelp.emitCode(5, 12));
        assertEquals("farm:bamboo:stalks=14:height=8", bamboo.emitCode(14, 8));
        assertEquals("farm:berry:ripe=7:thorn_risk=true", berry.emitCode(7, true));
        assertEquals("farm:dripleaf:small=3:big=5", dripleaf.emitCode(3, 5));
        assertEquals("farm:glow_berry:berries=9:light=11", glowBerry.emitCode(9, 11));
        assertEquals("farm:moss:spread=16:bonemeal=true", moss.emitCode(16, true));

        assertEquals(64, healthCheck.calculateScore(3, 2, true));
        assertEquals("farm:health:score=64:alerts=3", healthCheck.emitCode(64, 3));
    }
}
