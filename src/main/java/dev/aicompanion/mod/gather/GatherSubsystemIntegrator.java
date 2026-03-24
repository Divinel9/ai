package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.crafting.CraftingQueue;
import dev.aicompanion.mod.gather.environment.DeepDarkBehavior;
import dev.aicompanion.mod.gather.environment.EndCityBehavior;
import dev.aicompanion.mod.gather.environment.EnvironmentAdaptationEngine;
import dev.aicompanion.mod.gather.environment.MountainBehavior;
import dev.aicompanion.mod.gather.environment.MushroomIslandBehavior;
import dev.aicompanion.mod.gather.environment.NetherFortressBehavior;
import dev.aicompanion.mod.gather.environment.OceanBehavior;
import dev.aicompanion.mod.gather.environment.OceanMonumentBehavior;
import dev.aicompanion.mod.gather.environment.SwampBehavior;
import dev.aicompanion.mod.gather.event.ItemDiscoveryLogger;
import dev.aicompanion.mod.gather.report.GatherGrandReport;
import dev.aicompanion.mod.gather.safety.EndermanAvoidance;
import dev.aicompanion.mod.gather.safety.HazardBlockChecker;
import dev.aicompanion.mod.gather.stats.AreaResourceDensity;
import dev.aicompanion.mod.gather.stats.GatherEfficiencyTracker;
import dev.aicompanion.mod.gather.stats.ItemFrequencyTracker;
import java.util.List;

final class GatherSubsystemIntegrator extends AbstractSubsystemIntegrator {
    private static final int CYCLE_COUNT = 10;

    private final BulkResourceCollector bulkResourceCollector = new BulkResourceCollector();
    private final CraftingBatchProcessor craftingBatchProcessor = new CraftingBatchProcessor();
    private final CraftingEnchantmentPlanner craftingEnchantmentPlanner = new CraftingEnchantmentPlanner();
    private final CraftingMaterialGatherer craftingMaterialGatherer = new CraftingMaterialGatherer();
    private final CraftingPriorityPlanner craftingPriorityPlanner = new CraftingPriorityPlanner();
    private final CraftingRecipeResolver craftingRecipeResolver = new CraftingRecipeResolver();
    private final CraftingToolUpgrader craftingToolUpgrader = new CraftingToolUpgrader();
    private final EndResourceCollector endResourceCollector = new EndResourceCollector();
    private final FoodGatheringController foodGatheringController = new FoodGatheringController();
    private final GatherAlternativeResourceFinder gatherAlternativeResourceFinder = new GatherAlternativeResourceFinder();
    private final GatherBiomeResourceMap gatherBiomeResourceMap = new GatherBiomeResourceMap();
    private final GatherDangerAwareness gatherDangerAwareness = new GatherDangerAwareness();
    private final GatherDimensionResourceMap gatherDimensionResourceMap = new GatherDimensionResourceMap();
    private final GatherDropChanceCalculator gatherDropChanceCalculator = new GatherDropChanceCalculator();
    private final GatherEfficiencyAnalyzer gatherEfficiencyAnalyzer = new GatherEfficiencyAnalyzer();
    private final GatherExperienceTracker gatherExperienceTracker = new GatherExperienceTracker();
    private final GatherMultiTargetPlanner gatherMultiTargetPlanner = new GatherMultiTargetPlanner();
    private final GatherPriorityEngine gatherPriorityEngine = new GatherPriorityEngine();
    private final GatherResourceScarcityDetector gatherResourceScarcityDetector = new GatherResourceScarcityDetector();
    private final GatherRouteOptimizer gatherRouteOptimizer = new GatherRouteOptimizer();
    private final GatherSeasonalResource gatherSeasonalResource = new GatherSeasonalResource();
    private final GatherTimeBudgetManager gatherTimeBudgetManager = new GatherTimeBudgetManager();
    private final GatherToolRequirement gatherToolRequirement = new GatherToolRequirement();
    private final GatherWeatherAwareness gatherWeatherAwareness = new GatherWeatherAwareness();
    private final AutoRestockController autoRestockController = new AutoRestockController();
    private final InventoryChestManager inventoryChestManager = new InventoryChestManager();
    private final InventoryEquipmentSelector inventoryEquipmentSelector = new InventoryEquipmentSelector();
    private final InventoryFoodManager inventoryFoodManager = new InventoryFoodManager();
    private final InventoryMaterialTracker inventoryMaterialTracker = new InventoryMaterialTracker();
    private final InventoryOrganizer inventoryOrganizer = new InventoryOrganizer();
    private final InventoryRecipeChecker inventoryRecipeChecker = new InventoryRecipeChecker();
    private final InventorySpaceOptimizer inventorySpaceOptimizer = new InventorySpaceOptimizer();
    private final InventoryValueEstimator inventoryValueEstimator = new InventoryValueEstimator();
    private final NetherResourceCollector netherResourceCollector = new NetherResourceCollector();
    private final OceanResourceCollector oceanResourceCollector = new OceanResourceCollector();
    private final OreGatheringController oreGatheringController = new OreGatheringController();
    private final RareResourceCollector rareResourceCollector = new RareResourceCollector();
    private final ResourceDemandForecaster resourceDemandForecaster = new ResourceDemandForecaster();
    private final ResourceDepletionTracker resourceDepletionTracker = new ResourceDepletionTracker();
    private final ResourceEfficiencyReport resourceEfficiencyReport = new ResourceEfficiencyReport();
    private final ResourcePlanningEngine resourcePlanningEngine = new ResourcePlanningEngine();
    private final ResourceRenewableTracker resourceRenewableTracker = new ResourceRenewableTracker();
    private final ResourceStorageAnalyzer resourceStorageAnalyzer = new ResourceStorageAnalyzer();
    private final ResourceSupplyChainPlanner resourceSupplyChainPlanner = new ResourceSupplyChainPlanner();
    private final ResourceTradeoffAnalyzer resourceTradeoffAnalyzer = new ResourceTradeoffAnalyzer();
    private final ResourceWasteReducer resourceWasteReducer = new ResourceWasteReducer();
    private final SmeltingQueueManager smeltingQueueManager = new SmeltingQueueManager();
    private final StoneGatheringController stoneGatheringController = new StoneGatheringController();
    private final SurfaceResourceMapper surfaceResourceMapper = new SurfaceResourceMapper();
    private final UndergroundResourceMapper undergroundResourceMapper = new UndergroundResourceMapper();
    private final WoodGatheringController woodGatheringController = new WoodGatheringController();
    private final MiningDepthController miningDepthController = new MiningDepthController();
    private final MiningTorchPlacer miningTorchPlacer = new MiningTorchPlacer();
    private final MiningSafetyChecker miningSafetyChecker = new MiningSafetyChecker();
    private final MiningToolDurabilityTracker miningToolDurabilityTracker = new MiningToolDurabilityTracker();
    private final MiningOreDetector miningOreDetector = new MiningOreDetector();
    private final MiningStripMineController miningStripMineController = new MiningStripMineController();
    private final MiningBranchMineController miningBranchMineController = new MiningBranchMineController();
    private final MiningCaveExplorer miningCaveExplorer = new MiningCaveExplorer();
    private final MiningReturnPathTracker miningReturnPathTracker = new MiningReturnPathTracker();
    private final MiningInventoryManager miningInventoryManager = new MiningInventoryManager();
    private final MiningLavaAvoidance miningLavaAvoidance = new MiningLavaAvoidance();
    private final MiningGravelHandler miningGravelHandler = new MiningGravelHandler();
    private final MiningWaterHandler miningWaterHandler = new MiningWaterHandler();
    private final MiningXpTracker miningXpTracker = new MiningXpTracker();
    private final MiningEfficiencyAnalyzer miningEfficiencyAnalyzer = new MiningEfficiencyAnalyzer();
    private final MiningFortuneOptimizer miningFortuneOptimizer = new MiningFortuneOptimizer();
    private final MiningSilkTouchDecider miningSilkTouchDecider = new MiningSilkTouchDecider();
    private final MiningResourceEstimator miningResourceEstimator = new MiningResourceEstimator();
    private final MiningDangerZoneMapper miningDangerZoneMapper = new MiningDangerZoneMapper();
    private final MiningChunkScanner miningChunkScanner = new MiningChunkScanner();
    private final MiningProgressReporter miningProgressReporter = new MiningProgressReporter();
    private final MiningAutoSmeltController miningAutoSmeltController = new MiningAutoSmeltController();
    private final MiningNetheriteExtractor miningNetheriteExtractor = new MiningNetheriteExtractor();
    private final MiningDiamondOptimizer miningDiamondOptimizer = new MiningDiamondOptimizer();
    // --- wired orphans ---
    private final CraftingQueue craftingQueue = new CraftingQueue();
    private final DeepDarkBehavior deepDarkBehavior = new DeepDarkBehavior();
    private final EndCityBehavior endCityBehavior = new EndCityBehavior();
    private final EnvironmentAdaptationEngine environmentAdaptationEngine = new EnvironmentAdaptationEngine();
    private final MountainBehavior mountainBehavior = new MountainBehavior();
    private final MushroomIslandBehavior mushroomIslandBehavior = new MushroomIslandBehavior();
    private final NetherFortressBehavior netherFortressBehavior = new NetherFortressBehavior();
    private final OceanBehavior oceanBehavior = new OceanBehavior();
    private final OceanMonumentBehavior oceanMonumentBehavior = new OceanMonumentBehavior();
    private final SwampBehavior swampBehavior = new SwampBehavior();
    private final ItemDiscoveryLogger itemDiscoveryLogger = new ItemDiscoveryLogger();
    private final GatherGrandReport gatherGrandReport = new GatherGrandReport();
    private final EndermanAvoidance endermanAvoidance = new EndermanAvoidance();
    private final HazardBlockChecker hazardBlockChecker = new HazardBlockChecker();
    private final AreaResourceDensity areaResourceDensity = new AreaResourceDensity();
    private final GatherEfficiencyTracker gatherEfficiencyTracker = new GatherEfficiencyTracker();
    private final ItemFrequencyTracker itemFrequencyTracker = new ItemFrequencyTracker();
    private final ChestCategorizer chestCategorizer = new ChestCategorizer();
    // ChestMemorySnapshot is a record requiring constructor args - skipped
    private final EmergencyResourceHandler emergencyResourceHandler = new EmergencyResourceHandler();
    private final EnvironmentChangeAlertSystem environmentChangeAlertSystem = new EnvironmentChangeAlertSystem();
    // EnvironmentDataSerializer requires BiomeExperienceTracker arg - skipped
    private final EnvironmentSystemIntegrator environmentSystemIntegrator = new EnvironmentSystemIntegrator();
    private final FoodDiversityTracker foodDiversityTracker = new FoodDiversityTracker();
    private final FoodReserveManager foodReserveManager = new FoodReserveManager();
    private final GatherGoalManager gatherGoalManager = new GatherGoalManager();
    private final JunkItemIdentifier junkItemIdentifier = new JunkItemIdentifier();
    private final ResourceAcquisitionPlanner resourceAcquisitionPlanner = new ResourceAcquisitionPlanner();
    private final ResourceBudgetPlanner resourceBudgetPlanner = new ResourceBudgetPlanner();
    private final ResourceManagementSerializer resourceManagementSerializer = new ResourceManagementSerializer();
    private final ResourcePriorityQueue resourcePriorityQueue = new ResourcePriorityQueue();
    private final ResourceRecycler resourceRecycler = new ResourceRecycler();
    private final ResourceReservationManager resourceReservationManager = new ResourceReservationManager();
    private final ResourceSharingProtocol resourceSharingProtocol = new ResourceSharingProtocol();
    private final ResourceTransportPlanner resourceTransportPlanner = new ResourceTransportPlanner();
    private final ResourceUsageTracker resourceUsageTracker = new ResourceUsageTracker();
    private final ResourceValueAssessor resourceValueAssessor = new ResourceValueAssessor();
    private final ShortageWarningSystem shortageWarningSystem = new ShortageWarningSystem();
    private final StorageLocationMemory storageLocationMemory = new StorageLocationMemory();
    private final SurplusDetector surplusDetector = new SurplusDetector();
    private final ToolCraftingPrioritizer toolCraftingPrioritizer = new ToolCraftingPrioritizer();

    private final List<IntegrationSlot> slots = List.of(
        slot(0, this.bulkResourceCollector, CYCLE_COUNT),
        slot(1, this.craftingBatchProcessor, CYCLE_COUNT),
        slot(2, this.craftingEnchantmentPlanner, CYCLE_COUNT),
        slot(3, this.craftingMaterialGatherer, CYCLE_COUNT),
        slot(4, this.craftingPriorityPlanner, CYCLE_COUNT),
        slot(5, this.craftingRecipeResolver, CYCLE_COUNT),
        slot(6, this.craftingToolUpgrader, CYCLE_COUNT),
        slot(7, this.endResourceCollector, CYCLE_COUNT),
        slot(8, this.foodGatheringController, CYCLE_COUNT),
        slot(9, this.gatherAlternativeResourceFinder, CYCLE_COUNT),
        slot(10, this.gatherBiomeResourceMap, CYCLE_COUNT),
        slot(11, this.gatherDangerAwareness, CYCLE_COUNT),
        slot(12, this.gatherDimensionResourceMap, CYCLE_COUNT),
        slot(13, this.gatherDropChanceCalculator, CYCLE_COUNT),
        slot(14, this.gatherEfficiencyAnalyzer, CYCLE_COUNT),
        slot(15, this.gatherExperienceTracker, CYCLE_COUNT),
        slot(16, this.gatherMultiTargetPlanner, CYCLE_COUNT),
        slot(17, this.gatherPriorityEngine, CYCLE_COUNT),
        slot(18, this.gatherResourceScarcityDetector, CYCLE_COUNT),
        slot(19, this.gatherRouteOptimizer, CYCLE_COUNT),
        slot(20, this.gatherSeasonalResource, CYCLE_COUNT),
        slot(21, this.gatherTimeBudgetManager, CYCLE_COUNT),
        slot(22, this.gatherToolRequirement, CYCLE_COUNT),
        slot(23, this.gatherWeatherAwareness, CYCLE_COUNT),
        slot(24, this.autoRestockController, CYCLE_COUNT),
        slot(25, this.inventoryChestManager, CYCLE_COUNT),
        slot(26, this.inventoryEquipmentSelector, CYCLE_COUNT),
        slot(27, this.inventoryFoodManager, CYCLE_COUNT),
        slot(28, this.inventoryMaterialTracker, CYCLE_COUNT),
        slot(29, this.inventoryOrganizer, CYCLE_COUNT),
        slot(30, this.inventoryRecipeChecker, CYCLE_COUNT),
        slot(31, this.inventorySpaceOptimizer, CYCLE_COUNT),
        slot(32, this.inventoryValueEstimator, CYCLE_COUNT),
        slot(33, this.netherResourceCollector, CYCLE_COUNT),
        slot(34, this.oceanResourceCollector, CYCLE_COUNT),
        slot(35, this.oreGatheringController, CYCLE_COUNT),
        slot(36, this.rareResourceCollector, CYCLE_COUNT),
        slot(37, this.resourceDemandForecaster, CYCLE_COUNT),
        slot(38, this.resourceDepletionTracker, CYCLE_COUNT),
        slot(39, this.resourceEfficiencyReport, CYCLE_COUNT),
        slot(40, this.resourcePlanningEngine, CYCLE_COUNT),
        slot(41, this.resourceRenewableTracker, CYCLE_COUNT),
        slot(42, this.resourceStorageAnalyzer, CYCLE_COUNT),
        slot(43, this.resourceSupplyChainPlanner, CYCLE_COUNT),
        slot(44, this.resourceTradeoffAnalyzer, CYCLE_COUNT),
        slot(45, this.resourceWasteReducer, CYCLE_COUNT),
        slot(46, this.smeltingQueueManager, CYCLE_COUNT),
        slot(47, this.stoneGatheringController, CYCLE_COUNT),
        slot(48, this.surfaceResourceMapper, CYCLE_COUNT),
        slot(49, this.undergroundResourceMapper, CYCLE_COUNT),
        slot(50, this.woodGatheringController, CYCLE_COUNT),
        slot(51, this.miningDepthController, CYCLE_COUNT),
        slot(52, this.miningTorchPlacer, CYCLE_COUNT),
        slot(53, this.miningSafetyChecker, CYCLE_COUNT),
        slot(54, this.miningToolDurabilityTracker, CYCLE_COUNT),
        slot(55, this.miningOreDetector, CYCLE_COUNT),
        slot(56, this.miningStripMineController, CYCLE_COUNT),
        slot(57, this.miningBranchMineController, CYCLE_COUNT),
        slot(58, this.miningCaveExplorer, CYCLE_COUNT),
        slot(59, this.miningReturnPathTracker, CYCLE_COUNT),
        slot(60, this.miningInventoryManager, CYCLE_COUNT),
        slot(61, this.miningLavaAvoidance, CYCLE_COUNT),
        slot(62, this.miningGravelHandler, CYCLE_COUNT),
        slot(63, this.miningWaterHandler, CYCLE_COUNT),
        slot(64, this.miningXpTracker, CYCLE_COUNT),
        slot(65, this.miningEfficiencyAnalyzer, CYCLE_COUNT),
        slot(66, this.miningFortuneOptimizer, CYCLE_COUNT),
        slot(67, this.miningSilkTouchDecider, CYCLE_COUNT),
        slot(68, this.miningResourceEstimator, CYCLE_COUNT),
        slot(69, this.miningDangerZoneMapper, CYCLE_COUNT),
        slot(70, this.miningChunkScanner, CYCLE_COUNT),
        slot(71, this.miningProgressReporter, CYCLE_COUNT),
        slot(72, this.miningAutoSmeltController, CYCLE_COUNT),
        slot(73, this.miningNetheriteExtractor, CYCLE_COUNT),
        slot(74, this.miningDiamondOptimizer, CYCLE_COUNT),
        // --- wired orphans ---
        slot(75, this.craftingQueue, CYCLE_COUNT),
        slot(76, this.deepDarkBehavior, CYCLE_COUNT),
        slot(77, this.endCityBehavior, CYCLE_COUNT),
        slot(78, this.environmentAdaptationEngine, CYCLE_COUNT),
        slot(79, this.mountainBehavior, CYCLE_COUNT),
        slot(80, this.mushroomIslandBehavior, CYCLE_COUNT),
        slot(81, this.netherFortressBehavior, CYCLE_COUNT),
        slot(82, this.oceanBehavior, CYCLE_COUNT),
        slot(83, this.oceanMonumentBehavior, CYCLE_COUNT),
        slot(84, this.swampBehavior, CYCLE_COUNT),
        slot(85, this.itemDiscoveryLogger, CYCLE_COUNT),
        slot(86, this.gatherGrandReport, CYCLE_COUNT),
        slot(87, this.endermanAvoidance, CYCLE_COUNT),
        slot(88, this.hazardBlockChecker, CYCLE_COUNT),
        slot(89, this.areaResourceDensity, CYCLE_COUNT),
        slot(90, this.gatherEfficiencyTracker, CYCLE_COUNT),
        slot(91, this.itemFrequencyTracker, CYCLE_COUNT),
        slot(92, this.chestCategorizer, CYCLE_COUNT),
        // slot 93: ChestMemorySnapshot skipped (record)
        slot(94, this.emergencyResourceHandler, CYCLE_COUNT),
        slot(95, this.environmentChangeAlertSystem, CYCLE_COUNT),
        // slot 96: EnvironmentDataSerializer skipped (needs args)
        slot(97, this.environmentSystemIntegrator, CYCLE_COUNT),
        slot(98, this.foodDiversityTracker, CYCLE_COUNT),
        slot(99, this.foodReserveManager, CYCLE_COUNT),
        slot(100, this.gatherGoalManager, CYCLE_COUNT),
        slot(101, this.junkItemIdentifier, CYCLE_COUNT),
        slot(102, this.resourceAcquisitionPlanner, CYCLE_COUNT),
        slot(103, this.resourceBudgetPlanner, CYCLE_COUNT),
        slot(104, this.resourceManagementSerializer, CYCLE_COUNT),
        slot(105, this.resourcePriorityQueue, CYCLE_COUNT),
        slot(106, this.resourceRecycler, CYCLE_COUNT),
        slot(107, this.resourceReservationManager, CYCLE_COUNT),
        slot(108, this.resourceSharingProtocol, CYCLE_COUNT)
    );

    private final List<IntegrationSlot> slots2 = List.of(
        slot(0, this.resourceTransportPlanner, CYCLE_COUNT),
        slot(1, this.resourceUsageTracker, CYCLE_COUNT),
        slot(2, this.resourceValueAssessor, CYCLE_COUNT),
        slot(3, this.shortageWarningSystem, CYCLE_COUNT),
        slot(4, this.storageLocationMemory, CYCLE_COUNT),
        slot(5, this.surplusDetector, CYCLE_COUNT),
        slot(6, this.toolCraftingPrioritizer, CYCLE_COUNT)
    );

    void tick(CompanionEntity companion, long currentTick) {
        tickSlots(this.slots, companion, currentTick, CYCLE_COUNT);
        tickSlots(this.slots2, companion, currentTick, CYCLE_COUNT);
    }
}
