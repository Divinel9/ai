package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;

final class FarmingSubsystemIntegrator extends AbstractSubsystemIntegrator {
    private static final int CYCLE_COUNT = 10;

    private final FarmingAutoFertilizer farmingAutoFertilizer = new FarmingAutoFertilizer();
    private final FarmingAutoHarvester farmingAutoHarvester = new FarmingAutoHarvester();
    private final FarmingAutoPlanter farmingAutoPlanter = new FarmingAutoPlanter();
    private final FarmingAutoWaterer farmingAutoWaterer = new FarmingAutoWaterer();
    private final FarmingAzaleaController farmingAzaleaController = new FarmingAzaleaController();
    private final FarmingBambooController farmingBambooController = new FarmingBambooController();
    private final FarmingBerryController farmingBerryController = new FarmingBerryController();
    private final FarmingBeehiveManager farmingBeehiveManager = new FarmingBeehiveManager();
    private final FarmingBoneMealOptimizer farmingBoneMealOptimizer = new FarmingBoneMealOptimizer();
    private final FarmingCactusController farmingCactusController = new FarmingCactusController();
    private final FarmingChorusFruitController farmingChorusFruitController = new FarmingChorusFruitController();
    private final FarmingCocoaBeanController farmingCocoaBeanController = new FarmingCocoaBeanController();
    private final FarmingCompostManager farmingCompostManager = new FarmingCompostManager();
    private final FarmingComposterTracker farmingComposterTracker = new FarmingComposterTracker();
    private final FarmingCropDiversityTracker farmingCropDiversityTracker = new FarmingCropDiversityTracker();
    private final FarmingCropHealthMonitor farmingCropHealthMonitor = new FarmingCropHealthMonitor();
    private final FarmingCropValueRanker farmingCropValueRanker = new FarmingCropValueRanker();
    private final FarmingDripleafController farmingDripleafController = new FarmingDripleafController();
    private final FarmingFenceBuilder farmingFenceBuilder = new FarmingFenceBuilder();
    private final FarmingFieldExpansionPlanner farmingFieldExpansionPlanner = new FarmingFieldExpansionPlanner();
    private final FarmingFieldLayout farmingFieldLayout = new FarmingFieldLayout();
    private final FarmingFlowerGarden farmingFlowerGarden = new FarmingFlowerGarden();
    private final FarmingGatePlacer farmingGatePlacer = new FarmingGatePlacer();
    private final FarmingGlowBerryController farmingGlowBerryController = new FarmingGlowBerryController();
    private final FarmingGrowthMonitor farmingGrowthMonitor = new FarmingGrowthMonitor();
    private final FarmingGrowthPredictor farmingGrowthPredictor = new FarmingGrowthPredictor();
    private final FarmingHarvestCalendar farmingHarvestCalendar = new FarmingHarvestCalendar();
    private final FarmingHarvestEstimator farmingHarvestEstimator = new FarmingHarvestEstimator();
    private final FarmingHarvestOptimizer farmingHarvestOptimizer = new FarmingHarvestOptimizer();
    private final FarmingHoePlanner farmingHoePlanner = new FarmingHoePlanner();
    private final FarmingIrrigationPlanner farmingIrrigationPlanner = new FarmingIrrigationPlanner();
    private final FarmingIrrigationExpander farmingIrrigationExpander = new FarmingIrrigationExpander();
    private final FarmingKelpController farmingKelpController = new FarmingKelpController();
    private final FarmingLichenController farmingLichenController = new FarmingLichenController();
    private final FarmingLayoutOptimizer farmingLayoutOptimizer = new FarmingLayoutOptimizer();
    private final FarmingLightOptimizer farmingLightOptimizer = new FarmingLightOptimizer();
    private final FarmingLightManager farmingLightManager = new FarmingLightManager();
    private final FarmingMossController farmingMossController = new FarmingMossController();
    private final FarmingMushroomController farmingMushroomController = new FarmingMushroomController();
    private final FarmingNetherWartController farmingNetherWartController = new FarmingNetherWartController();
    private final FarmingObsidianFarm farmingObsidianFarm = new FarmingObsidianFarm();
    private final FarmingPathwayBuilder farmingPathwayBuilder = new FarmingPathwayBuilder();
    private final FarmingPestControl farmingPestControl = new FarmingPestControl();
    private final FarmingPestDetector farmingPestDetector = new FarmingPestDetector();
    private final FarmingPumpkinMelonController farmingPumpkinMelonController = new FarmingPumpkinMelonController();
    private final FarmingScarecrowPlacer farmingScarecrowPlacer = new FarmingScarecrowPlacer();
    private final FarmingSeaPickleFarm farmingSeaPickleFarm = new FarmingSeaPickleFarm();
    private final FarmingSeasonalCalendar farmingSeasonalCalendar = new FarmingSeasonalCalendar();
    private final FarmingSeasonalPlanner farmingSeasonalPlanner = new FarmingSeasonalPlanner();
    private final FarmingSeedSelector farmingSeedSelector = new FarmingSeedSelector();
    private final FarmingSignPlacer farmingSignPlacer = new FarmingSignPlacer();
    private final FarmingSoilQualityAnalyzer farmingSoilQualityAnalyzer = new FarmingSoilQualityAnalyzer();
    private final FarmingSpaceOptimizer farmingSpaceOptimizer = new FarmingSpaceOptimizer();
    private final FarmingSporeBlossom farmingSporeBlossom = new FarmingSporeBlossom();
    private final FarmingStorageManager farmingStorageManager = new FarmingStorageManager();
    private final FarmingSugarCaneController farmingSugarCaneController = new FarmingSugarCaneController();
    private final FarmingSweetBerryFarm farmingSweetBerryFarm = new FarmingSweetBerryFarm();
    private final FarmingToolSelector farmingToolSelector = new FarmingToolSelector();
    private final FarmingTorchPlacer farmingTorchPlacer = new FarmingTorchPlacer();
    private final FarmingTreeFarm farmingTreeFarm = new FarmingTreeFarm();
    private final FarmingTurtleEggFarm farmingTurtleEggFarm = new FarmingTurtleEggFarm();
    private final FarmingWartBlockFarm farmingWartBlockFarm = new FarmingWartBlockFarm();
    private final FarmingWaterBucketPlacer farmingWaterBucketPlacer = new FarmingWaterBucketPlacer();
    private final FarmingWaterDistanceCalculator farmingWaterDistanceCalculator = new FarmingWaterDistanceCalculator();
    private final FarmingWaterSourceOptimizer farmingWaterSourceOptimizer = new FarmingWaterSourceOptimizer();
    private final FarmingYieldPredictor farmingYieldPredictor = new FarmingYieldPredictor();
    // --- wired orphans ---
    private final BambooFarmSystem bambooFarmSystem = new BambooFarmSystem();
    private final BeetrootFarmingSpecialist beetrootFarmingSpecialist = new BeetrootFarmingSpecialist();
    private final BerryFarmSystem berryFarmSystem = new BerryFarmSystem();
    private final CactusFarmingSpecialist cactusFarmingSpecialist = new CactusFarmingSpecialist();
    private final CocoaFarmingSpecialist cocoaFarmingSpecialist = new CocoaFarmingSpecialist();
    private final DripleafFarmSystem dripleafFarmSystem = new DripleafFarmSystem();
    private final FarmingAchievements farmingAchievements = new FarmingAchievements();
    private final FarmingAdvancedCompost farmingAdvancedCompost = new FarmingAdvancedCompost();
    private final FarmingAutoSeedRetriever farmingAutoSeedRetriever = new FarmingAutoSeedRetriever();
    private final FarmingAutomationLevel farmingAutomationLevel = new FarmingAutomationLevel();
    private final FarmingBoundaryMarker farmingBoundaryMarker = new FarmingBoundaryMarker();
    private final FarmingChestPipeline farmingChestPipeline = new FarmingChestPipeline();
    private final FarmingCollectionPoint farmingCollectionPoint = new FarmingCollectionPoint();
    private final FarmingCompanionSkill farmingCompanionSkill = new FarmingCompanionSkill();
    private final FarmingCropCalendar farmingCropCalendar = new FarmingCropCalendar();
    private final FarmingCropDiseaseSimulator farmingCropDiseaseSimulator = new FarmingCropDiseaseSimulator();
    private final FarmingDroughtResponse farmingDroughtResponse = new FarmingDroughtResponse();
    private final FarmingExperienceTracker farmingExperienceTracker = new FarmingExperienceTracker();
    private final FarmingFenceAutoRepair farmingFenceAutoRepair = new FarmingFenceAutoRepair();
    private final FarmingFieldNamer farmingFieldNamer = new FarmingFieldNamer();
    private final FarmingFieldPartitioner farmingFieldPartitioner = new FarmingFieldPartitioner();
    private final FarmingFloodDetector farmingFloodDetector = new FarmingFloodDetector();
    private final FarmingGreenhouseDetector farmingGreenhouseDetector = new FarmingGreenhouseDetector();
    private final FarmingHarvestBasket farmingHarvestBasket = new FarmingHarvestBasket();
    private final FarmingHarvestTimingOptimizer farmingHarvestTimingOptimizer = new FarmingHarvestTimingOptimizer();
    private final FarmingInterruptHandler farmingInterruptHandler = new FarmingInterruptHandler();
    private final FarmingIrrigationEfficiency farmingIrrigationEfficiency = new FarmingIrrigationEfficiency();
    private final FarmingLaborScheduler farmingLaborScheduler = new FarmingLaborScheduler();
    private final FarmingModeSelector farmingModeSelector = new FarmingModeSelector();
    private final FarmingMoonlightFarming farmingMoonlightFarming = new FarmingMoonlightFarming();
    private final FarmingNearestFieldFinder farmingNearestFieldFinder = new FarmingNearestFieldFinder();
    private final FarmingRainBonusDetector farmingRainBonusDetector = new FarmingRainBonusDetector();
    private final FarmingReplantPrioritizer farmingReplantPrioritizer = new FarmingReplantPrioritizer();
    private final FarmingReportGenerator farmingReportGenerator = new FarmingReportGenerator();
    private final FarmingRouteOptimizer farmingRouteOptimizer = new FarmingRouteOptimizer();
    private final FarmingSeedBreeder farmingSeedBreeder = new FarmingSeedBreeder();
    private final FarmingSoilQualityTracker farmingSoilQualityTracker = new FarmingSoilQualityTracker();
    private final FarmingWeatherImpactAnalyzer farmingWeatherImpactAnalyzer = new FarmingWeatherImpactAnalyzer();
    private final FarmingWeatherShelter farmingWeatherShelter = new FarmingWeatherShelter();
    private final FlowerFarmSystem flowerFarmSystem = new FlowerFarmSystem();
    private final GlowBerryFarmSystem glowBerryFarmSystem = new GlowBerryFarmSystem();
    private final MelonFarmingSpecialist melonFarmingSpecialist = new MelonFarmingSpecialist();
    private final MossFarmSystem mossFarmSystem = new MossFarmSystem();
    private final TreeFarmSystem treeFarmSystem = new TreeFarmSystem();
    private final WheatFarmingSpecialist wheatFarmingSpecialist = new WheatFarmingSpecialist();

    private final List<IntegrationSlot> slots = List.of(
        slot(0, this.farmingAutoFertilizer, CYCLE_COUNT),
        slot(1, this.farmingAutoHarvester, CYCLE_COUNT),
        slot(2, this.farmingAutoPlanter, CYCLE_COUNT),
        slot(3, this.farmingAutoWaterer, CYCLE_COUNT),
        slot(4, this.farmingAzaleaController, CYCLE_COUNT),
        slot(5, this.farmingBambooController, CYCLE_COUNT),
        slot(6, this.farmingBerryController, CYCLE_COUNT),
        slot(7, this.farmingBeehiveManager, CYCLE_COUNT),
        slot(8, this.farmingBoneMealOptimizer, CYCLE_COUNT),
        slot(9, this.farmingCactusController, CYCLE_COUNT),
        slot(10, this.farmingChorusFruitController, CYCLE_COUNT),
        slot(11, this.farmingCocoaBeanController, CYCLE_COUNT),
        slot(12, this.farmingCompostManager, CYCLE_COUNT),
        slot(13, this.farmingComposterTracker, CYCLE_COUNT),
        slot(14, this.farmingCropDiversityTracker, CYCLE_COUNT),
        slot(15, this.farmingCropHealthMonitor, CYCLE_COUNT),
        slot(16, this.farmingCropValueRanker, CYCLE_COUNT),
        slot(17, this.farmingDripleafController, CYCLE_COUNT),
        slot(18, this.farmingFenceBuilder, CYCLE_COUNT),
        slot(19, this.farmingFieldExpansionPlanner, CYCLE_COUNT),
        slot(20, this.farmingFieldLayout, CYCLE_COUNT),
        slot(21, this.farmingFlowerGarden, CYCLE_COUNT),
        slot(22, this.farmingGatePlacer, CYCLE_COUNT),
        slot(23, this.farmingGlowBerryController, CYCLE_COUNT),
        slot(24, this.farmingGrowthMonitor, CYCLE_COUNT),
        slot(25, this.farmingGrowthPredictor, CYCLE_COUNT),
        slot(26, this.farmingHarvestCalendar, CYCLE_COUNT),
        slot(27, this.farmingHarvestEstimator, CYCLE_COUNT),
        slot(28, this.farmingHarvestOptimizer, CYCLE_COUNT),
        slot(29, this.farmingHoePlanner, CYCLE_COUNT),
        slot(30, this.farmingIrrigationPlanner, CYCLE_COUNT),
        slot(31, this.farmingIrrigationExpander, CYCLE_COUNT),
        slot(32, this.farmingKelpController, CYCLE_COUNT),
        slot(33, this.farmingLichenController, CYCLE_COUNT),
        slot(34, this.farmingLayoutOptimizer, CYCLE_COUNT),
        slot(35, this.farmingLightOptimizer, CYCLE_COUNT),
        slot(36, this.farmingLightManager, CYCLE_COUNT),
        slot(37, this.farmingMossController, CYCLE_COUNT),
        slot(38, this.farmingMushroomController, CYCLE_COUNT),
        slot(39, this.farmingNetherWartController, CYCLE_COUNT),
        slot(40, this.farmingObsidianFarm, CYCLE_COUNT),
        slot(41, this.farmingPathwayBuilder, CYCLE_COUNT),
        slot(42, this.farmingPestControl, CYCLE_COUNT),
        slot(43, this.farmingPestDetector, CYCLE_COUNT),
        slot(44, this.farmingPumpkinMelonController, CYCLE_COUNT),
        slot(45, this.farmingScarecrowPlacer, CYCLE_COUNT),
        slot(46, this.farmingSeaPickleFarm, CYCLE_COUNT),
        slot(47, this.farmingSeasonalCalendar, CYCLE_COUNT),
        slot(48, this.farmingSeasonalPlanner, CYCLE_COUNT),
        slot(49, this.farmingSeedSelector, CYCLE_COUNT),
        slot(50, this.farmingSignPlacer, CYCLE_COUNT),
        slot(51, this.farmingSoilQualityAnalyzer, CYCLE_COUNT),
        slot(52, this.farmingSpaceOptimizer, CYCLE_COUNT),
        slot(53, this.farmingSporeBlossom, CYCLE_COUNT),
        slot(54, this.farmingStorageManager, CYCLE_COUNT),
        slot(55, this.farmingSugarCaneController, CYCLE_COUNT),
        slot(56, this.farmingSweetBerryFarm, CYCLE_COUNT),
        slot(57, this.farmingToolSelector, CYCLE_COUNT),
        slot(58, this.farmingTorchPlacer, CYCLE_COUNT),
        slot(59, this.farmingTreeFarm, CYCLE_COUNT),
        slot(60, this.farmingTurtleEggFarm, CYCLE_COUNT),
        slot(61, this.farmingWartBlockFarm, CYCLE_COUNT),
        slot(62, this.farmingWaterBucketPlacer, CYCLE_COUNT),
        slot(63, this.farmingWaterDistanceCalculator, CYCLE_COUNT),
        slot(64, this.farmingWaterSourceOptimizer, CYCLE_COUNT),
        slot(65, this.farmingYieldPredictor, CYCLE_COUNT),
        // --- wired orphans ---
        slot(66, this.bambooFarmSystem, CYCLE_COUNT),
        slot(67, this.beetrootFarmingSpecialist, CYCLE_COUNT),
        slot(68, this.berryFarmSystem, CYCLE_COUNT),
        slot(69, this.cactusFarmingSpecialist, CYCLE_COUNT),
        slot(70, this.cocoaFarmingSpecialist, CYCLE_COUNT),
        slot(71, this.dripleafFarmSystem, CYCLE_COUNT),
        slot(72, this.farmingAchievements, CYCLE_COUNT),
        slot(73, this.farmingAdvancedCompost, CYCLE_COUNT),
        slot(74, this.farmingAutoSeedRetriever, CYCLE_COUNT),
        slot(75, this.farmingAutomationLevel, CYCLE_COUNT),
        slot(76, this.farmingBoundaryMarker, CYCLE_COUNT),
        slot(77, this.farmingChestPipeline, CYCLE_COUNT),
        slot(78, this.farmingCollectionPoint, CYCLE_COUNT),
        slot(79, this.farmingCompanionSkill, CYCLE_COUNT),
        slot(80, this.farmingCropCalendar, CYCLE_COUNT),
        slot(81, this.farmingCropDiseaseSimulator, CYCLE_COUNT),
        slot(82, this.farmingDroughtResponse, CYCLE_COUNT),
        slot(83, this.farmingExperienceTracker, CYCLE_COUNT),
        slot(84, this.farmingFenceAutoRepair, CYCLE_COUNT),
        slot(85, this.farmingFieldNamer, CYCLE_COUNT),
        slot(86, this.farmingFieldPartitioner, CYCLE_COUNT),
        slot(87, this.farmingFloodDetector, CYCLE_COUNT),
        slot(88, this.farmingGreenhouseDetector, CYCLE_COUNT),
        slot(89, this.farmingHarvestBasket, CYCLE_COUNT),
        slot(90, this.farmingHarvestTimingOptimizer, CYCLE_COUNT),
        slot(91, this.farmingInterruptHandler, CYCLE_COUNT),
        slot(92, this.farmingIrrigationEfficiency, CYCLE_COUNT),
        slot(93, this.farmingLaborScheduler, CYCLE_COUNT),
        slot(94, this.farmingModeSelector, CYCLE_COUNT),
        slot(95, this.farmingMoonlightFarming, CYCLE_COUNT),
        slot(96, this.farmingNearestFieldFinder, CYCLE_COUNT),
        slot(97, this.farmingRainBonusDetector, CYCLE_COUNT),
        slot(98, this.farmingReplantPrioritizer, CYCLE_COUNT),
        slot(99, this.farmingReportGenerator, CYCLE_COUNT),
        slot(100, this.farmingRouteOptimizer, CYCLE_COUNT),
        slot(101, this.farmingSeedBreeder, CYCLE_COUNT),
        slot(102, this.farmingSoilQualityTracker, CYCLE_COUNT),
        slot(103, this.farmingWeatherImpactAnalyzer, CYCLE_COUNT),
        slot(104, this.farmingWeatherShelter, CYCLE_COUNT),
        slot(105, this.flowerFarmSystem, CYCLE_COUNT),
        slot(106, this.glowBerryFarmSystem, CYCLE_COUNT),
        slot(107, this.melonFarmingSpecialist, CYCLE_COUNT),
        slot(108, this.mossFarmSystem, CYCLE_COUNT),
        slot(109, this.treeFarmSystem, CYCLE_COUNT),
        slot(110, this.wheatFarmingSpecialist, CYCLE_COUNT)
    );

    void tick(CompanionEntity companion, long currentTick) {
        tickSlots(this.slots, companion, currentTick, CYCLE_COUNT);
    }
}
