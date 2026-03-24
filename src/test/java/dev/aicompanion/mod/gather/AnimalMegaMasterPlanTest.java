package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.block.Blocks;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

final class AnimalMegaMasterPlanTest {
    @Test
    void breedingScheduleGrowthEscapePenAndClassificationHelpersStayStable() {
        AnimalBreedingScheduler scheduler = new AnimalBreedingScheduler();
        AnimalClassifier classifier = new AnimalClassifier();
        AnimalGrowthTracker growthTracker = new AnimalGrowthTracker();
        AnimalEscapeDetector escapeDetector = new AnimalEscapeDetector();
        AnimalHealthMonitor healthMonitor = new AnimalHealthMonitor();
        AnimalPenDetector penDetector = new AnimalPenDetector();

        assertEquals(7000L, scheduler.schedule("cow", 1000L));
        assertEquals("animal:breed:type=cow:next=7000", scheduler.emitCode("cow", scheduler.getNextBreedTime("cow")));
        assertEquals("animal:class:type=cow:roles=breeding,food,resource", classifier.emitCode("cow"));
        assertEquals(24000L, growthTracker.getTimeToAdult(true, 0L));
        assertEquals("animal:baby:type=sheep:adult_in=24000", growthTracker.emitCode("sheep", 24000L));
        assertEquals(1, escapeDetector.detectEscapedCount(List.of(new BlockPos(0, 64, 0), new BlockPos(8, 64, 0)), new BlockPos(0, 64, 0), 4));
        assertEquals("animal:escaped:type=cow:count=1:pen=primary", escapeDetector.emitCode("cow", 1, "primary"));
        assertTrue(healthMonitor.isLowHealth(0.2D));
        assertEquals("animal:health_low:type=cow:hp=20:pos=2,64,3", healthMonitor.emitCode("cow", 0.2D, new BlockPos(2, 64, 3)));
        assertEquals(
            "animal:pen:pos=1,64,1:intact=true:size=16",
            penDetector.emitCode(penDetector.detect(new BlockPos(1, 64, 1), 12, 12, 16))
        );
    }

    @Test
    void feedPredictionAndDetailedStatsStayStable() {
        FeedStockManager feedStockManager = new FeedStockManager();
        FeedStockManager.FeedStatus feedStatus = feedStockManager.checkFeedStock("cow", 3, java.util.Map.of("wheat", 6));
        AnimalStatsDashboard statsDashboard = new AnimalStatsDashboard();

        assertEquals(2400L, feedStockManager.predictFeedShortage("cow", 6, 3));
        assertEquals("animal:feed_low:type=wheat:remaining=6:depletes_in=2400", feedStockManager.emitPredictionCode("cow", feedStatus, 2400L));
        assertEquals("animal:stats:type=cow:count=5:bred=1:produced=3", statsDashboard.emitDetailedCode("cow", 5, 1, 3));
    }

    @Test
    void penHarvestGenerationTradeAndSpecialistHelpersStayStable() {
        PenDesigner penDesigner = new PenDesigner();
        AnimalProductHarvester harvester = new AnimalProductHarvester();
        GenerationTracker generationTracker = new GenerationTracker();
        AnimalTradeAdvisor tradeAdvisor = new AnimalTradeAdvisor();
        AnimalProtectionSystem protectionSystem = new AnimalProtectionSystem();
        CowAnimalSpecialist cowSpecialist = new CowAnimalSpecialist();
        SheepAnimalSpecialist sheepSpecialist = new SheepAnimalSpecialist();
        ChickenAnimalSpecialist chickenSpecialist = new ChickenAnimalSpecialist();

        PenDesigner.PenBlueprint blueprint = penDesigner.designPen("cow", 5);
        assertEquals("animal:pen_design:type=cow:size=20:blocks=17", penDesigner.emitCode("cow", blueprint));
        assertEquals("animal:shear:count=1:wool=3", harvester.emitShearCode(1, 3));
        assertEquals("animal:milk:count=2", harvester.emitMilkCode(2));
        assertEquals("animal:eggs:collected=4", harvester.emitEggCode(4));
        generationTracker.registerOriginal("cow:parent_a");
        generationTracker.registerOriginal("cow:parent_b");
        generationTracker.recordBirth("cow:child:1", "cow:parent_a", "cow:parent_b");
        assertEquals("animal:generation:id=cow:child:1:value=1", generationTracker.emitCode("cow:child:1"));
        assertEquals("animal:trade_advice:type=sheep:primary=wool_to_emerald", tradeAdvisor.emitCode("sheep"));
        assertEquals("animal:patrol:type=cow:priority=high", protectionSystem.patrolPriorityCode("cow", true));
        assertEquals("animal:cow:count=6:milk=2:leather=1", cowSpecialist.emitCode(6, 2, 1));
        assertEquals("animal:sheep:count=5:wool=8:shear_ready=true", sheepSpecialist.emitCode(5, 8, true));
        assertEquals("animal:chicken:count=7:eggs=3:feathers=5", chickenSpecialist.emitCode(7, 3, 5));
    }

    @Test
    void specialistExtensionsForPigThroughTurtleStayStable() {
        PigAnimalSpecialist pig = new PigAnimalSpecialist();
        RabbitAnimalSpecialist rabbit = new RabbitAnimalSpecialist();
        HorseAnimalSpecialist horse = new HorseAnimalSpecialist();
        LlamaAnimalSpecialist llama = new LlamaAnimalSpecialist();
        CatAnimalSpecialist cat = new CatAnimalSpecialist();
        WolfAnimalSpecialist wolf = new WolfAnimalSpecialist();
        ParrotAnimalSpecialist parrot = new ParrotAnimalSpecialist();
        BeeAnimalSpecialist bee = new BeeAnimalSpecialist();
        FoxAnimalSpecialist fox = new FoxAnimalSpecialist();
        TurtleAnimalSpecialist turtle = new TurtleAnimalSpecialist();

        assertEquals("animal:pig:count=6:carrots=12:saddles=1", pig.emitCode(6, 12, 1));
        assertEquals("animal:rabbit:count=4:hide=3:foot=1", rabbit.emitCode(4, 3, 1));
        assertEquals("animal:horse:count=2:saddles=1:armor=1:transport_ready=true", horse.emitCode(2, 1, 1, true));
        assertEquals("animal:llama:count=3:carriers=2:storage=30", llama.emitCode(3, 2, 30));
        assertEquals("animal:cat:count=2:creeper_buffer=6", cat.emitCode(2, 6));
        assertEquals("animal:wolf:count=4:escort=8", wolf.emitCode(4, 8));
        assertEquals("animal:parrot:count=2:alert_range=12", parrot.emitCode(2, 12));
        assertEquals("animal:bee:count=5:hives=2:honey=7", bee.emitCode(5, 2, 7));
        assertEquals("animal:fox:count=3:collected=9", fox.emitCode(3, 9));
        assertEquals("animal:turtle:count=4:scutes=2", turtle.emitCode(4, 2));
    }

    @Test
    void penOperationsStorageAndJournalHelpersStayStable() {
        AnimalPenLightingManager lightingManager = new AnimalPenLightingManager();
        AnimalPenExpander expander = new AnimalPenExpander();
        AnimalRelocator relocator = new AnimalRelocator();
        AnimalAutoFeeder autoFeeder = new AnimalAutoFeeder();
        AnimalPopulationModel populationModel = new AnimalPopulationModel();
        AnimalSlaughterDecider slaughterDecider = new AnimalSlaughterDecider();
        AnimalProductStorage productStorage = new AnimalProductStorage();
        AnimalPenSecurityChecker securityChecker = new AnimalPenSecurityChecker();
        AnimalJournal journal = new AnimalJournal();

        assertTrue(lightingManager.needsLighting(5));
        assertEquals("animal:pen_light:pen=primary:light=5:torches=3", lightingManager.emitCode("primary", 5, lightingManager.torchesNeeded(5, 24)));
        assertEquals("animal:pen_expand:direction=south:blocks=4", expander.emitCode(expander.planExpansion(6, 20)));
        assertEquals("animal:relocate:type=bee:from=primary:to=overflow:distance=6", relocator.emitCode("bee", "primary", "overflow", 6));
        assertEquals("animal:auto_feed:type=carrot:delivered=4", autoFeeder.emitCode("carrot", autoFeeder.deliveredCount(9, 6)));
        assertEquals(5, populationModel.predictPopulation("pig", 3, 12000));
        assertEquals("animal:population_predict:type=pig:ticks=12000:count=5", populationModel.emitCode("pig", 5, 12000));
        assertEquals("animal:slaughter_plan:type=cow:count=3", slaughterDecider.emitCode("cow", slaughterDecider.selectForSlaughter("cow", 8, 5, 2400L)));
        assertEquals("animal:stored:product=wool:count=9:chest=2,64,3", productStorage.emitCode("wool", 9, new BlockPos(2, 64, 3)));
        assertEquals("animal:security:pen=primary:score=100", securityChecker.emitCode("primary", securityChecker.score(true, true, true)));
        journal.record("cow", "breed");
        journal.record("cow", "milk");
        assertEquals("animal:journal:entries=2", journal.emitCode());
    }

    @Test
    void pipelinesAndUtilityStatusesStayStable() {
        AnimalPipelinePlanner pipelinePlanner = new AnimalPipelinePlanner();
        AnimalUtilityAnalyzer utilityAnalyzer = new AnimalUtilityAnalyzer();

        assertEquals("animal:pipeline:feed_breed:type=pig:feed=4:target=8", pipelinePlanner.feedBreedCode("pig", 4, 8));
        assertEquals("animal:pipeline:wool:wool=12:dye=3", pipelinePlanner.woolCode(12, 3));
        assertEquals("animal:pipeline:milk:milk=5:bucket=2", pipelinePlanner.milkCode(5, 2));
        assertEquals("animal:pipeline:egg:eggs=8:seeds=14", pipelinePlanner.eggCode(8, 14));
        assertEquals("animal:pipeline:meat:type=rabbit:count=2", pipelinePlanner.meatCode("rabbit", 2));
        assertEquals("animal:pipeline:leather:leather=6:armor=2", pipelinePlanner.leatherCode(6, 2));
        assertEquals("animal:pipeline:bee:honey=4:sugar=7", pipelinePlanner.beeCode(4, 7));
        assertEquals("animal:pipeline:horse:saddles=1:armor=2", pipelinePlanner.horseCode(1, 2));
        assertEquals("animal:pipeline:wolf:wolves=3:combat=9", pipelinePlanner.wolfCode(3, 9));
        assertEquals("animal:pipeline:trade:type=fox:products=5", pipelinePlanner.tradeCode("fox", 5));
        assertEquals("animal:sound:type=wolf:state=distress", utilityAnalyzer.soundCode("wolf", true));
        assertEquals("animal:behavior:type=horse:movement=7", utilityAnalyzer.behaviorCode("horse", 7));
        assertEquals("animal:pen_efficiency:type=bee:score=82", utilityAnalyzer.efficiencyCode("bee", 82));
        assertEquals("animal:feed_efficiency:type=pig:ratio=2", utilityAnalyzer.feedEfficiencyCode("pig", 10, 4));
        assertEquals("animal:productivity:type=sheep:score=3", utilityAnalyzer.productivityCode("sheep", 12, 4));
        assertEquals("animal:cleanup:items=6", utilityAnalyzer.cleanupCode(6));
        assertEquals("animal:nametag:type=cat:named=2", utilityAnalyzer.nametagCode("cat", 2));
        assertEquals("animal:transport:type=llama:distance=24", utilityAnalyzer.transportCode("llama", 24));
        assertEquals("animal:stress:type=cow:score=50", utilityAnalyzer.stressCode("cow", 8, 16));
        assertEquals("animal:diversity:types=6", utilityAnalyzer.diversityCode(6));
    }

    @Test
    void systemCompletionHelpersStayStable() {
        AnimalSystemCodec codec = new AnimalSystemCodec();
        AnimalAlertSystem alertSystem = new AnimalAlertSystem();
        AnimalSystemHealthCheck healthCheck = new AnimalSystemHealthCheck();
        AnimalSettings settings = new AnimalSettings();
        AnimalLearningTracker learningTracker = new AnimalLearningTracker();
        AnimalLocationTracker locationTracker = new AnimalLocationTracker();
        AnimalReportGenerator reportGenerator = new AnimalReportGenerator();
        AnimalGoalManager goalManager = new AnimalGoalManager();
        AnimalEventBus eventBus = new AnimalEventBus();
        AnimalSystemManager systemManager = new AnimalSystemManager();

        settings.setTarget("cow", 12);
        learningTracker.record("cow", true);
        learningTracker.record("cow", false);
        locationTracker.update("cow", new BlockPos(8, 64, 9));
        eventBus.publish("birth", "cow");
        NbtCompound encoded = codec.encode(Map.of("cow", 8, "sheep", 5), Map.of("cow", 12, "sheep", 8), eventBus.latest());

        assertEquals("animal:codec:herd=2:goal=2", codec.emitCode(encoded));
        assertEquals("animal:alert:birth:type=cow:count=1", alertSystem.birthCode("cow", 1));
        assertEquals("animal:alert:escape:type=sheep:count=2", alertSystem.escapeCode("sheep", 2));
        assertEquals("animal:alert:slaughter:type=pig:count=3", alertSystem.slaughterCode("pig", 3));
        assertEquals("animal:system_health:type=cow:grade=watch", healthCheck.emitCode("cow", healthCheck.grade(true, 82, 0.5D)));
        assertEquals("animal:settings:type=cow:target=12:alerts=true", settings.emitCode("cow", settings.resolveTarget("cow", 8)));
        assertEquals("animal:learning:type=cow:attempts=2:success=1:rate=50", learningTracker.emitCode("cow"));
        assertEquals("animal:location:type=cow:pos=8,64,9", locationTracker.emitCode("cow"));
        assertEquals("animal:report:types=2:total=13:max_gap=4", reportGenerator.emitCode(Map.of("cow", 8, "sheep", 5), Map.of("cow", 12, "sheep", 8)));
        assertEquals("animal:goal:type=cow:current=8:target=12:mode=grow", goalManager.emitCode("cow", 8, 12));
        assertEquals("animal:event_bus:size=1:latest=birth:cow", eventBus.emitCode());
        assertEquals(
            "animal:system:type=cow:health=grade=watch:goal=mode=grow:report=max_gap=4:events=latest=birth:cow",
            systemManager.emitCode("cow", "animal:system_health:type=cow:grade=watch", "animal:goal:type=cow:current=8:target=12:mode=grow", "animal:report:types=2:total=13:max_gap=4", "animal:event_bus:size=1:latest=birth:cow")
        );
    }

    @Test
    void trainingMountLoyaltyAlertAndShelterHelpersStayStable() {
        AnimalSkillTrainer trainer = new AnimalSkillTrainer();
        AnimalMountPreparation mountPreparation = new AnimalMountPreparation();
        AnimalPetLoyalty loyalty = new AnimalPetLoyalty();
        AnimalAlertSystem alertSystem = new AnimalAlertSystem();
        AnimalNightShelter nightShelter = new AnimalNightShelter();
        ServerWorld world = Mockito.mock(ServerWorld.class);
        HostileEntity hostile = Mockito.mock(HostileEntity.class);
        Mockito.when(hostile.isAlive()).thenReturn(true);
        Mockito.when(world.getEntitiesByClass(
            ArgumentMatchers.eq(HostileEntity.class),
            ArgumentMatchers.any(Box.class),
            ArgumentMatchers.any()
        )).thenReturn(List.of(hostile));
        Mockito.when(world.isRaining()).thenReturn(false);
        Mockito.when(world.isThundering()).thenReturn(false);

        assertEquals(40, trainer.trainAnimal("wolf:alpha", "guard", 4));
        assertEquals("animal:training:id=wolf:alpha:skill=guard:progress=40:mastered=false", trainer.emitCode("wolf:alpha", "guard"));
        AnimalMountPreparation.MountPlan mountPlan = mountPreparation.prepareMounting("horse:1", 80);
        assertEquals("animal:mount:id=horse:1:tame_ready=false:saddle_ready=true:armor_ready=true:attempts_remaining=4", mountPreparation.emitCode("horse:1", mountPlan));
        assertEquals(25, loyalty.trackLoyalty("cat:1", "cat", 2));
        assertEquals("animal:loyalty:id=cat:1:type=cat:value=25:level=warming", loyalty.emitCode("cat:1", "cat"));
        assertEquals(1, alertSystem.checkHostileNearPen(new BlockPos(3, 64, 3), AnimalAlertSystem.ALERT_HOSTILE_RADIUS, world));
        assertEquals("animal:alert:hostile:pos=3,64,3:count=1:radius=20", alertSystem.hostileCode(new BlockPos(3, 64, 3), 1, AnimalAlertSystem.ALERT_HOSTILE_RADIUS));
        assertEquals("animal:night_shelter:pos=5,64,5:needed=true", nightShelter.emitCode(new BlockPos(5, 64, 5), nightShelter.ensureNightShelter(new BlockPos(5, 64, 5), world, 14000L)));
    }

    @Test
    void waterLightCleanupQualityAndComfortHelpersStayStable() {
        AnimalWaterSupplyChecker waterSupplyChecker = new AnimalWaterSupplyChecker();
        AnimalPenLightingManager lightingManager = new AnimalPenLightingManager();
        AnimalPenCleaner cleaner = new AnimalPenCleaner();
        AnimalProductQualityScorer qualityScorer = new AnimalProductQualityScorer();
        AnimalComfortScorer comfortScorer = new AnimalComfortScorer();
        ServerWorld world = Mockito.mock(ServerWorld.class);
        Mockito.when(world.getBlockState(new BlockPos(0, 64, 0))).thenReturn(Blocks.WATER.getDefaultState());
        Mockito.when(world.getBlockState(new BlockPos(0, 64, 1))).thenReturn(Blocks.SHORT_GRASS.getDefaultState());
        Mockito.when(world.getBlockState(new BlockPos(1, 64, 0))).thenReturn(Blocks.AIR.getDefaultState());
        Mockito.when(world.getBlockState(new BlockPos(1, 64, 1))).thenReturn(Blocks.AIR.getDefaultState());
        Mockito.when(world.getLightLevel(new BlockPos(0, 64, 0))).thenReturn(7);
        Mockito.when(world.getLightLevel(new BlockPos(0, 64, 1))).thenReturn(9);
        Mockito.when(world.getLightLevel(new BlockPos(1, 64, 0))).thenReturn(8);
        Mockito.when(world.getLightLevel(new BlockPos(1, 64, 1))).thenReturn(11);

        assertTrue(waterSupplyChecker.checkWaterSupply(new BlockPos(0, 64, 0), new BlockPos(1, 64, 1), world));
        assertEquals("animal:water_supply:blocks=1:ok=true", waterSupplyChecker.emitCode(1, true));
        assertEquals(7, lightingManager.checkLighting(new BlockPos(0, 64, 0), new BlockPos(1, 64, 1), world));
        AnimalPenCleaner.CleanupPlan cleanupPlan = cleaner.planCleanup(cleaner.assessCleanliness(new BlockPos(0, 64, 0), new BlockPos(1, 64, 1), world));
        assertEquals("animal:cleanup:debris=1:actions=1", cleaner.emitCode(cleanupPlan));
        assertEquals("animal:product_quality:type=wool:score=82", qualityScorer.emitCode("wool", qualityScorer.scoreProductQuality("wool", 80, 60)));
        assertEquals("animal:comfort:score=100", comfortScorer.emitCode(comfortScorer.calculateComfort(20, 10, true, true)));
    }

    @Test
    void herdMigrationLurePenningAndStorageHelpersStayStable() {
        AnimalHerdBehavior herdBehavior = new AnimalHerdBehavior();
        AnimalWildMigration wildMigration = new AnimalWildMigration();
        AnimalLureSystem lureSystem = new AnimalLureSystem();
        AnimalPenningAutomation penningAutomation = new AnimalPenningAutomation();
        AnimalProductStorage productStorage = new AnimalProductStorage();

        assertEquals(
            List.of(new BlockPos(8, 64, 0), new BlockPos(0, 64, 8)),
            herdBehavior.simulateHerdMovement(List.of(new BlockPos(20, 64, 0), new BlockPos(0, 64, 20)), new BlockPos(0, 64, 0))
        );
        assertEquals("animal:migration:biome=plains:pattern=grazer_peak:tick=0", wildMigration.predictMigration("plains", 0L));
        assertEquals("animal:lure:type=pig:food=carrot:target=3,64,4:radius=10", lureSystem.emitCode(lureSystem.lureAnimal("pig", new BlockPos(3, 64, 4))));
        assertEquals("animal:penning:type=cow:pen=5,64,6:target=9:batches=3", penningAutomation.emitCode(penningAutomation.automatePenning("cow", new BlockPos(5, 64, 6), 9)));
        assertEquals(
            "animal:storage_pipeline:product=wool:from=1,64,1:to=10,64,10:distance=18:direct=true",
            productStorage.emitPipelineCode(productStorage.buildStoragePipeline("wool", new BlockPos(1, 64, 1), new BlockPos(10, 64, 10)))
        );
    }

    @Test
    void rareRoutineEvacuationAchievementAndSkillHelpersStayStable() {
        AnimalRareEncounterLog rareEncounterLog = new AnimalRareEncounterLog();
        AnimalBreedingAchievements breedingAchievements = new AnimalBreedingAchievements();
        AnimalDailyRoutine dailyRoutine = new AnimalDailyRoutine();
        AnimalEmergencyEvacuation emergencyEvacuation = new AnimalEmergencyEvacuation();
        AnimalHusbandrySkill husbandrySkill = new AnimalHusbandrySkill();

        rareEncounterLog.logRareEncounter("mooshroom", new BlockPos(7, 64, 8), 1200L);
        husbandrySkill.addExperience("breed", 40);
        husbandrySkill.addExperience("heal", 20);

        assertEquals("animal:rare_encounter:type=mooshroom:pos=7,64,8:tick=1200", rareEncounterLog.emitCode());
        assertTrue(breedingAchievements.checkAchievement("first_breed", Map.of("cow", 1)));
        assertEquals("animal:routine:tasks=6:first=feed:primary", dailyRoutine.emitCode(dailyRoutine.generateDailyRoutine(List.of("primary", "overflow"), 5000L)));
        assertEquals(
            "animal:evacuate:threat=fire:from=1,64,1:to=8,64,8:priority=1:distance=14",
            emergencyEvacuation.emitCode(emergencyEvacuation.planEvacuation(new BlockPos(1, 64, 1), "fire", new BlockPos(8, 64, 8)))
        );
        assertEquals("animal:husbandry_skill:xp=140:level=1", husbandrySkill.emitCode());
    }

    @Test
    void weatherSeasonAgeProductionAndFeedHelpersStayStable() {
        AnimalWeatherProtection weatherProtection = new AnimalWeatherProtection();
        AnimalSeasonalBreeding seasonalBreeding = new AnimalSeasonalBreeding();
        AnimalAgeTracker ageTracker = new AnimalAgeTracker();
        AnimalProductionHistory productionHistory = new AnimalProductionHistory();
        AnimalFeedOptimizer feedOptimizer = new AnimalFeedOptimizer();

        productionHistory.recordProduction("sheep:1", "wool", 3, 200L);

        assertEquals("animal:weather_risk:type=thunderstorm:risk=critical:shelter=false:pen=2,64,2", weatherProtection.assessWeatherRisk("thunderstorm", new BlockPos(2, 64, 2), false));
        assertEquals("animal:breeding_season:type=cow:active=true", seasonalBreeding.emitCode("cow", seasonalBreeding.isBreedingSeason("cow", 0L)));
        assertEquals("animal:age:id=cow:1:ticks=12000:stage=baby", ageTracker.emitCode("cow:1", ageTracker.trackAge("cow:1", 1000L, 13000L)));
        assertEquals("animal:production_history:id=sheep:1:entries=1:latest=wool,3", productionHistory.emitCode("sheep:1"));
        assertEquals(
            "animal:feed_optimize:types=2:total=17:waste_tolerance=0.1",
            feedOptimizer.emitCode(feedOptimizer.optimizeFeedDistribution(Map.of("cow", 20, "sheep", 5), Map.of("cow", 6, "sheep", 4)))
        );
    }

    @Test
    void flockDefenseProcessingSystemAndIntegratorHelpersStayStable() {
        AnimalFlockManager flockManager = new AnimalFlockManager();
        AnimalDefenseFormation defenseFormation = new AnimalDefenseFormation();
        AnimalProductProcessingChain processingChain = new AnimalProductProcessingChain();
        AnimalSystemHealthCheck systemHealthCheck = new AnimalSystemHealthCheck();
        AnimalIntegratorTick integratorTick = new AnimalIntegratorTick();
        ServerWorld world = Mockito.mock(ServerWorld.class);
        HostileEntity hostile = Mockito.mock(HostileEntity.class);
        Mockito.when(hostile.isAlive()).thenReturn(true);
        Mockito.when(world.getEntitiesByClass(
            ArgumentMatchers.eq(HostileEntity.class),
            ArgumentMatchers.any(Box.class),
            ArgumentMatchers.any()
        )).thenReturn(List.of(hostile));

        assertEquals("animal:flock:type=sheep:current=5:target=10:mode=grow", flockManager.manageFlockSize("sheep", 5, 10));
        assertEquals(List.of(new BlockPos(9, 64, 9)), defenseFormation.formDefensivePosition(List.of(new BlockPos(8, 64, 8)), new BlockPos(4, 64, 4)));
        assertEquals("animal:processing:type=wool:steps=3:final=craft_carpet", processingChain.emitCode("wool", processingChain.planProcessingChain("wool")));
        assertEquals("animal:system_status:pens=2:state=animal.system.ok:grade=ok", systemHealthCheck.generateSystemStatus(List.of("primary", "overflow")));
        assertEquals("animal:integrator:tick=run:hostiles=1:routine=6", integratorTick.tick(40L, world));
    }
}
