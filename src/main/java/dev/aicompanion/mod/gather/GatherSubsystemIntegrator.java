package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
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
        slot(74, this.miningDiamondOptimizer, CYCLE_COUNT)
    );

    void tick(CompanionEntity companion, long currentTick) {
        tickSlots(this.slots, companion, currentTick, CYCLE_COUNT);
    }
}
