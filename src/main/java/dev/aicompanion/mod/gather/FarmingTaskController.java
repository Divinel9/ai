package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldView;
import net.minecraft.world.RaycastContext;

public final class FarmingTaskController {
    record FieldBounds(BlockPos min, BlockPos max, int area) {}
    record SavedFarmState(String action, String target, BlockPos fieldPos, int completedCount, int totalCount, long interruptedAtTick) {}

    static final int GROWTH_SAMPLE_SIZE = 10;
    static final int MAX_GROWTH_HISTORY = 5;
    static final int FARM_SIZE_SMALL_THRESHOLD = 16;
    static final int FARM_SIZE_LARGE_THRESHOLD = 64;
    static final int FARM_SCAN_RADIUS = 32;
    static final int FIELD_SCAN_MAX_RADIUS = 32;
    static final double FARM_SEARCH_RADIUS = 48.0D;
    static final int BONEMEAL_USE_INTERVAL_TICKS = 20;
    static final int EMERALD_CYCLE_WHEAT_THRESHOLD = 10;
    static final double DEFAULT_DAILY_CONSUMPTION = 6.0D;
    static final int LOW_FOOD_THRESHOLD_DAYS = 2;
    static final int FARM_TRIGGER_DAYS = 3;
    static final int MIN_FOOD_TYPES = 3;
    static final int EMERGENCY_FOOD_THRESHOLD = 1;
    static final int MIN_STOCKPILE = 10;
    static final int TARGET_STOCKPILE = 20;
    static final int WORLD_MIN_Y = -64;
    static final int WORLD_MAX_Y = 320;
    static final long GHOST_FIELD_CHECK_INTERVAL = 6000L;
    static final int MAX_CONTROLLER_ERRORS = 10;
    static final long RECOVERY_INTERVAL = 600L;
    static final long FARMING_TICK_INTERVAL = 20L;
    static final long IRRIGATION_CHECK_INTERVAL = 400L;
    static final long FENCE_CHECK_INTERVAL = 600L;
    static final long FARM_STATS_INTERVAL = 2400L;
    static final long FARM_HEALTH_CHECK_INTERVAL = 6000L;
    static final int AUTO_STORE_THRESHOLD = 32;
    static final int ANIMAL_FEED_RESERVE = 32;
    static final int TRADE_CROP_RESERVE = 64;
    static final int MIN_FARM_LIGHT = 7;
    static final int WATER_RANGE = 8;
    static final int FARM_TORCH_SPACING = 6;
    static final double AUTO_HARVEST_TRIGGER_RATIO = 0.7D;
    static final double HARVEST_PICKUP_RANGE = 3.0D;
    static final double BLOCKS_PER_SECOND = 4.3D;
    static final long TRAVEL_REPORT_INTERVAL = 600L;
    static final double FARM_TRAVEL_HOSTILE_RANGE = 12.0D;
    static final double FARM_TRAVEL_CAUTION_SPEED = 0.85D;
    static final double FARM_TRAVEL_DANGER_SPEED = 0.72D;
    static final String NBT_KEY_FARMING = "farming_data";
    static final List<String> CROP_ROTATION_ORDER = List.of("wheat", "carrot", "potato", "beetroot");
    static final List<String> TRACKED_FOOD_ITEMS = List.of(
        "bread",
        "wheat",
        "carrot",
        "potato",
        "beetroot",
        "cooked_beef",
        "cooked_porkchop",
        "cooked_chicken"
    );

    private final InventoryController inventoryController;
    private final FarmingSubsystemIntegrator farmingSubIntegrator = new FarmingSubsystemIntegrator();
    private final AutoFieldExpander autoFieldExpander = new AutoFieldExpander();
    private final CropRotationScheduler cropRotationScheduler = new CropRotationScheduler();
    private final FarmingCropRotation farmingCropRotation = new FarmingCropRotation();
    private final HarvestCalendar harvestCalendar = new HarvestCalendar();
    private final FarmingHarvestCalendar farmingHarvestCalendar = new FarmingHarvestCalendar();
    private final FarmEfficiencyDashboard farmEfficiencyDashboard = new FarmEfficiencyDashboard();
    private final CropSelectionAI cropSelectionAI = new CropSelectionAI();
    private final FarmEmergencyHandler farmEmergencyHandler = new FarmEmergencyHandler();
    private final FarmExpansionPlanner farmExpansionPlanner = new FarmExpansionPlanner();
    private final HarvestCelebration harvestCelebration = new HarvestCelebration();
    private final EmergencyFoodReserve emergencyFoodReserve = new EmergencyFoodReserve();
    private final FoodDiversityManager foodDiversityManager = new FoodDiversityManager();
    private final AutoCookingController autoCookingController = new AutoCookingController();
    private final FoodConsumptionPredictor foodConsumptionPredictor = new FoodConsumptionPredictor();
    private final FoodSupplyChain foodSupplyChain = new FoodSupplyChain();
    private final FoodSecurityReporter foodSecurityReporter = new FoodSecurityReporter();
    private final CropProtectionManager cropProtectionManager = new CropProtectionManager();
    private final AutoReplantController autoReplantController = new AutoReplantController();
    private final HarvestTimingOptimizer harvestTimingOptimizer = new HarvestTimingOptimizer();
    private final FarmingFieldManager farmingFieldManager = new FarmingFieldManager();
    private final FarmingBoneMealController farmingBoneMealController = new FarmingBoneMealController();
    private final FarmingBoneMealOptimizer farmingBoneMealOptimizer = new FarmingBoneMealOptimizer();
    private final FarmingGrowthPredictor farmingGrowthPredictor = new FarmingGrowthPredictor();
    private final FarmingSeedManager farmingSeedManager = new FarmingSeedManager();
    private final FarmingStatsCollector farmingStatsCollector = new FarmingStatsCollector();
    private final FarmingCropDiversifier farmingCropDiversifier = new FarmingCropDiversifier();
    private final FarmingPathOptimizer farmingPathOptimizer = new FarmingPathOptimizer();
    private final FarmingIrrigationChecker farmingIrrigationChecker = new FarmingIrrigationChecker();
    private final FarmingWaterSourceOptimizer farmingWaterSourceOptimizer = new FarmingWaterSourceOptimizer();
    private final FarmingSeedSelector farmingSeedSelector = new FarmingSeedSelector();
    private final FarmingFieldLayout farmingFieldLayout = new FarmingFieldLayout();
    private final FarmingIrrigationPlanner farmingIrrigationPlanner = new FarmingIrrigationPlanner();
    private final FarmingPestControl farmingPestControl = new FarmingPestControl();
    private final FarmingHarvestEstimator farmingHarvestEstimator = new FarmingHarvestEstimator();
    private final FarmingSeasonalPlanner farmingSeasonalPlanner = new FarmingSeasonalPlanner();
    private final FarmingStorageManager farmingStorageManager = new FarmingStorageManager();
    private final FarmingToolSelector farmingToolSelector = new FarmingToolSelector();
    private final FarmingFenceChecker farmingFenceChecker = new FarmingFenceChecker();
    private final FarmingSeedBank farmingSeedBank = new FarmingSeedBank();
    private final FarmingFertilizer farmingFertilizer = new FarmingFertilizer();
    private final FarmingMultiLevelPlanner farmingMultiLevelPlanner = new FarmingMultiLevelPlanner();
    private final FarmingEmeraldCycle farmingEmeraldCycle = new FarmingEmeraldCycle();
    private final FarmingIntegratorTick farmingIntegratorTick = new FarmingIntegratorTick();
    private final FarmingGrowthMonitor farmingGrowthMonitor = new FarmingGrowthMonitor();
    private final FarmingWeedRemover farmingWeedRemover = new FarmingWeedRemover();
    private final FarmingSoilAnalyzer farmingSoilAnalyzer = new FarmingSoilAnalyzer();
    private final FarmingSoilQualityAnalyzer farmingSoilQualityAnalyzer = new FarmingSoilQualityAnalyzer();
    private final FarmingHarvestSorter farmingHarvestSorter = new FarmingHarvestSorter();
    private final FarmingMaturityMap farmingMaturityMap = new FarmingMaturityMap();
    private final FarmingSeasonAdvisor farmingSeasonAdvisor = new FarmingSeasonAdvisor();
    private final FarmingYieldPredictor farmingYieldPredictor = new FarmingYieldPredictor();
    private final FarmingFieldPrioritizer farmingFieldPrioritizer = new FarmingFieldPrioritizer();
    private final FarmingFieldCreator farmingFieldCreator = new FarmingFieldCreator();
    private final FarmingDamageDetector farmingDamageDetector = new FarmingDamageDetector();
    private final FarmingFieldRepair farmingFieldRepair = new FarmingFieldRepair();
    private final FarmReportGenerator farmReportGenerator = new FarmReportGenerator();
    private final FarmingTradePrice farmingTradePrice = new FarmingTradePrice();
    private final FarmingLayoutOptimizer farmingLayoutOptimizer = new FarmingLayoutOptimizer();
    private final FarmingNightPolicy farmingNightPolicy = new FarmingNightPolicy();
    private final FarmingSeedTradeStrategy farmingSeedTradeStrategy = new FarmingSeedTradeStrategy();
    private final FarmingCropRiskDetector farmingCropRiskDetector = new FarmingCropRiskDetector();
    private final FarmingLightManager farmingLightManager = new FarmingLightManager();
    private final PotatoFarmingSpecialist potatoFarmingSpecialist = new PotatoFarmingSpecialist();
    private final CarrotFarmingSpecialist carrotFarmingSpecialist = new CarrotFarmingSpecialist();
    private final FarmingPlantingPattern farmingPlantingPattern = new FarmingPlantingPattern();
    private final FarmingSoilRecovery farmingSoilRecovery = new FarmingSoilRecovery();
    private final FarmingWaterFlowAnalyzer farmingWaterFlowAnalyzer = new FarmingWaterFlowAnalyzer();
    private final FarmingSurplusStorage farmingSurplusStorage = new FarmingSurplusStorage();
    private final FarmingPatrol farmingPatrol = new FarmingPatrol();
    private final FarmCreationPlantPipeline farmCreationPlantPipeline = new FarmCreationPlantPipeline();
    private final GrowthHarvestPipeline growthHarvestPipeline = new GrowthHarvestPipeline();
    private final HarvestStoragePipeline harvestStoragePipeline = new HarvestStoragePipeline();
    private final SurplusTradePipeline surplusTradePipeline = new SurplusTradePipeline();
    private final SeedRestockPipeline seedRestockPipeline = new SeedRestockPipeline();
    private final FarmingFieldComparator farmingFieldComparator = new FarmingFieldComparator();
    private final FarmingFieldRetirement farmingFieldRetirement = new FarmingFieldRetirement();
    private final FarmingGrowthAccelerator farmingGrowthAccelerator = new FarmingGrowthAccelerator();
    private final FarmingSecuritySystem farmingSecuritySystem = new FarmingSecuritySystem();
    private final FarmingCompostManager farmingCompostManager = new FarmingCompostManager();
    private final FarmingWeatherPrep farmingWeatherPrep = new FarmingWeatherPrep();
    private final FarmingAnimalProofing farmingAnimalProofing = new FarmingAnimalProofing();
    private final FarmingJournal farmingJournal = new FarmingJournal();
    private final FarmingAreaOptimizer farmingAreaOptimizer = new FarmingAreaOptimizer();
    private final FarmingAIManager farmingAIManager = new FarmingAIManager();
    private final MushroomFarmSystem mushroomFarmSystem = new MushroomFarmSystem();
    private final FarmingSystemHealthCheck farmingSystemHealthCheck = new FarmingSystemHealthCheck();
    private final Map<String, Long> plantedTickByCropType = new HashMap<>();
    private final Map<String, Deque<Long>> growthDurationHistory = new HashMap<>();
    private final Map<String, Integer> cumulativeYield = new HashMap<>();
    private final Map<String, Integer> plantCount = new HashMap<>();
    private int currentFarmPoiIndex;
    private long lastBoneMealTick = Long.MIN_VALUE;
    private String suspendedAction = "";
    private String suspendedTarget = "";
    private SavedFarmState savedFarmState;
    private AnimalTaskController animalTaskController;
    private TradeTaskController tradeTaskController;
    private UtilityTaskController utilityTaskController;
    private int farmingFailureCount;
    private long lastFieldIntegrityCheckTick = Long.MIN_VALUE;
    private double lastTickRuntimeMs;
    private long lastFarmRealismTick = Long.MIN_VALUE;
    private long lastFarmStatsTick = Long.MIN_VALUE;
    private long lastFarmHealthTick = Long.MIN_VALUE;
    private String lastFarmEvent = "";
    private String lastFarmEmotion = "farm:emotion=calm";
    private Map<String, Object> cachedFarmStats = Map.of();
    private long lastTravelReportTick = Long.MIN_VALUE;

    public FarmingTaskController(InventoryController inventoryController) {
        this.inventoryController = inventoryController;
    }

    public void setAnimalTaskController(AnimalTaskController animalTaskController) {
        this.animalTaskController = animalTaskController;
    }

    public void setTradeTaskController(TradeTaskController tradeTaskController) {
        this.tradeTaskController = tradeTaskController;
    }

    public void setUtilityTaskController(UtilityTaskController utilityTaskController) {
        this.utilityTaskController = utilityTaskController;
    }

    public void tick(CompanionEntity companion) {
        // V2 guard: gather controllers must not run independent behavior when SkillExecutorV2 is active
        if (companion != null && companion.getBrainV2() != null) return;
        long startedAt = System.nanoTime();
        try {
            if (companion == null || companion.getWorld() == null || companion.getBehaviorSettings() == null) {
                return;
            }
            long currentTick = Math.max(0L, companion.getWorld().getTime());
            try {
                this.farmingSubIntegrator.tick(companion, currentTick);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.debug("[FarmingTaskController] Swallowed exception", e);
            }
            if (this.farmingFailureCount >= MAX_CONTROLLER_ERRORS && Math.floorMod(currentTick, RECOVERY_INTERVAL) != 0L) {
                return;
            }
            tickInternal(companion);
            if (this.farmingFailureCount > 0) {
                this.farmingFailureCount--;
            }
        } catch (Exception exception) {
            this.farmingFailureCount++;
            companion.getBehaviorSettings().setLastWorkCycleSummary("farm:tick:error");
            AiCompanionMod.LOGGER.warn("Farming tick failure count={}", this.farmingFailureCount, exception);
        } finally {
            this.lastTickRuntimeMs = Math.max(0.0D, (double) (System.nanoTime() - startedAt) / 1_000_000.0D);
        }
    }

    private void tickInternal(CompanionEntity companion) {
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.FARMING_ASSIST) {
            return;
        }
        long currentTick = Math.max(0L, companion.getWorld().getTime());
        if (handlePlayerCommandInterrupt(companion, currentTick)) {
            return;
        }

        if (shouldPauseForNight(companion, companion.getBehaviorSettings().getRequestedFarmingAction())) {
            suspendFarming(companion);
            return;
        }
        if (!this.suspendedAction.isBlank() && !isNightTime(companion.getWorld().getTime())) {
            resumeFarming(companion);
        }

        String action = companion.getBehaviorSettings().getRequestedFarmingAction();
        if ("prepare_farmland".equals(action)) {
            tickPrepareFarmland(companion);
            return;
        }
        if ("plant_crops".equals(action)) {
            tickPlantCrops(companion);
            return;
        }
        if ("harvest_ripe".equals(action)) {
            tickHarvestRipe(companion);
            return;
        }
        if ("check_fence".equals(action)) {
            tickCheckFence(companion);
            return;
        }

        String realismStatus = tickFarmRealismSupport(companion);
        if (!realismStatus.isBlank()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(realismStatus);
            clear(companion);
            return;
        }
        tickBoneMealApplication(companion);
        updateV3FarmingSummary(companion);
        clear(companion);
    }

    private boolean handlePlayerCommandInterrupt(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return false;
        }
        if (shouldInterruptForPlayerCommand(companion, currentTick)) {
            interruptFarmingForPlayerCommand(companion, currentTick);
            return true;
        }
        if (this.savedFarmState != null
            && !companion.getBehaviorSettings().hasRecentPlayerCommandHold(currentTick)
            && companion.getBehaviorSettings().getRequestedFarmingAction().isBlank()) {
            return resumeInterruptedFarming(companion, currentTick);
        }
        return false;
    }

    private boolean shouldInterruptForPlayerCommand(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return false;
        }
        if (!companion.getBehaviorSettings().hasRecentPlayerCommandHold(currentTick)) {
            return false;
        }
        return !companion.getBehaviorSettings().getRequestedFarmingAction().isBlank()
            || !companion.getBehaviorSettings().getRequestedFarmingTarget().isBlank();
    }

    private void interruptFarmingForPlayerCommand(CompanionEntity companion, long currentTick) {
        if (companion == null || companion.getBehaviorSettings() == null) {
            return;
        }
        if (this.savedFarmState == null && !companion.getBehaviorSettings().getRequestedFarmingAction().isBlank()) {
            this.savedFarmState = captureFarmState(companion, currentTick);
        }
        companion.getNavigation().stop();
        companion.getBehaviorSettings().setRequestedFarmingAction("");
        companion.getBehaviorSettings().setRequestedFarmingTarget("");
        companion.getBehaviorSettings().setRequestedFarmingReplant(false);
        if (this.savedFarmState != null) {
            int remaining = Math.max(0, this.savedFarmState.totalCount() - this.savedFarmState.completedCount());
            String summary = "farm:interrupt:action=" + blankToDash(this.savedFarmState.action())
                + ":completed=" + this.savedFarmState.completedCount()
                + ":remaining=" + remaining
                + ":field=" + formatPos(this.savedFarmState.fieldPos());
            companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, summary, "interrupted", currentTick);
            companion.getMemorySystem().record(MemoryEventType.OBSERVATION, summary, 1, currentTick, this.savedFarmState.fieldPos());
        }
    }

    private SavedFarmState captureFarmState(CompanionEntity companion, long currentTick) {
        String action = companion.getBehaviorSettings().getRequestedFarmingAction();
        String target = companion.getBehaviorSettings().getRequestedFarmingTarget();
        BlockPos anchor = rememberedFarmAnchor(companion, companion.getBlockPos());
        BlockPos fieldPos = anchor == null ? companion.getBlockPos() : anchor;
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return new SavedFarmState(action, target, fieldPos.toImmutable(), 0, 0, currentTick);
        }
        FieldBounds bounds = detectFieldBounds(fieldPos, serverWorld);
        int totalCount = countFarmProgressTotal(serverWorld, bounds, action, target);
        int completedCount = countFarmProgressCompleted(serverWorld, bounds, action, target, totalCount);
        return new SavedFarmState(action, target, fieldPos.toImmutable(), completedCount, totalCount, currentTick);
    }

    private boolean resumeInterruptedFarming(CompanionEntity companion, long currentTick) {
        if (companion == null || this.savedFarmState == null) {
            return false;
        }
        BlockPos fieldPos = this.savedFarmState.fieldPos() == null ? companion.getBlockPos() : this.savedFarmState.fieldPos();
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            companion.getBehaviorSettings().setRequestedFarmingAction(this.savedFarmState.action());
            companion.getBehaviorSettings().setRequestedFarmingTarget(this.savedFarmState.target());
            companion.getBehaviorSettings().setLastWorkCycleSummary("farm:resume:action=" + blankToDash(this.savedFarmState.action()));
            this.savedFarmState = null;
            return true;
        }
        FieldBounds bounds = detectFieldBounds(fieldPos, serverWorld);
        if (bounds.area() <= 0) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("farm:resume:cancelled:field_missing");
            this.savedFarmState = null;
            return true;
        }
        if (companion.squaredDistanceTo(fieldPos.getX() + 0.5D, fieldPos.getY(), fieldPos.getZ() + 0.5D) > 6.25D) {
            if (!startFarmTravel(companion, fieldPos, "resume", 1.0D)) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("farm:resume:blocked:field=" + formatPos(fieldPos));
                this.savedFarmState = null;
            }
            return true;
        }
        companion.getBehaviorSettings().setRequestedFarmingAction(this.savedFarmState.action());
        companion.getBehaviorSettings().setRequestedFarmingTarget(this.savedFarmState.target());
        companion.getBehaviorSettings().setLastWorkCycleSummary(
            "farm:resume:action=" + blankToDash(this.savedFarmState.action())
                + ":field=" + formatPos(fieldPos)
                + ":progress=" + this.savedFarmState.completedCount() + "/" + Math.max(this.savedFarmState.totalCount(), this.savedFarmState.completedCount())
        );
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, companion.getBehaviorSettings().getLastWorkCycleSummary(), 1, currentTick, fieldPos);
        this.savedFarmState = null;
        return true;
    }

    private int countFarmProgressTotal(ServerWorld world, FieldBounds bounds, String action, String target) {
        if (world == null || bounds == null || bounds.area() <= 0) {
            return 0;
        }
        int total = 0;
        for (int x = bounds.min().getX(); x <= bounds.max().getX(); x++) {
            for (int z = bounds.min().getZ(); z <= bounds.max().getZ(); z++) {
                BlockPos soilPos = new BlockPos(x, bounds.min().getY(), z);
                BlockState soil = world.getBlockState(soilPos);
                BlockState crop = world.getBlockState(soilPos.up());
                if ("prepare_farmland".equals(action) || "expand_farmland".equals(action)) {
                    if (isTillableSoil(soil) || soil.isOf(Blocks.FARMLAND)) {
                        total++;
                    }
                    continue;
                }
                if ("plant_crops".equals(action) || "apply_bonemeal".equals(action)) {
                    if (soil.isOf(Blocks.FARMLAND)) {
                        total++;
                    }
                    continue;
                }
                if ("harvest_ripe".equals(action) || "harvest_special".equals(action)) {
                    if (isHarvestCandidate(crop, target)) {
                        total++;
                    }
                }
            }
        }
        return total;
    }

    private int countFarmProgressCompleted(ServerWorld world, FieldBounds bounds, String action, String target, int totalCount) {
        if (world == null || bounds == null || bounds.area() <= 0 || totalCount <= 0) {
            return 0;
        }
        int completed = 0;
        for (int x = bounds.min().getX(); x <= bounds.max().getX(); x++) {
            for (int z = bounds.min().getZ(); z <= bounds.max().getZ(); z++) {
                BlockPos soilPos = new BlockPos(x, bounds.min().getY(), z);
                BlockState soil = world.getBlockState(soilPos);
                BlockState crop = world.getBlockState(soilPos.up());
                if ("prepare_farmland".equals(action) || "expand_farmland".equals(action)) {
                    if (soil.isOf(Blocks.FARMLAND)) {
                        completed++;
                    }
                    continue;
                }
                if ("plant_crops".equals(action) || "apply_bonemeal".equals(action)) {
                    if (!crop.isAir()) {
                        completed++;
                    }
                    continue;
                }
                if ("harvest_ripe".equals(action) || "harvest_special".equals(action)) {
                    if (!isHarvestCandidate(crop, target) && (soil.isOf(Blocks.FARMLAND) || crop.isAir())) {
                        completed++;
                    }
                }
            }
        }
        return Math.min(totalCount, Math.max(0, completed));
    }

    private boolean isHarvestCandidate(BlockState state, String target) {
        if (state == null || state.isAir()) {
            return false;
        }
        if (state.getBlock() instanceof CropBlock cropBlock) {
            return cropBlock.isMature(state) && (target == null || target.isBlank() || normalizeCropType(state).equals(normalizeCropType(target)));
        }
        String normalizedCrop = normalizeCropType(state);
        if ("sugar_cane".equals(normalizedCrop) || "bamboo".equals(normalizedCrop) || "pumpkin".equals(normalizedCrop) || "melon".equals(normalizedCrop)) {
            return target == null || target.isBlank() || normalizedCrop.equals(normalizeCropType(target));
        }
        return false;
    }

    private boolean isTillableSoil(BlockState state) {
        return state != null && (state.isOf(Blocks.DIRT) || state.isOf(Blocks.GRASS_BLOCK) || state.isOf(Blocks.COARSE_DIRT));
    }

    private void tickPrepareFarmland(CompanionEntity companion) {
        ensurePreferredCropTarget(companion);
        FarmEmergencyHandler.EmergencyLevel emergencyLevel = detectFarmEmergencyLevel(companion);
        if (this.farmEmergencyHandler.shouldStopFarming(emergencyLevel)) {
            recordFailure(companion, this.farmEmergencyHandler.emitEmergencyCode(FarmEmergencyHandler.MOB_TRAMPLING, emergencyLevel));
            clear(companion);
            return;
        }
        BlockPos tillPos = findNearbyTillableSoil(companion);
        if (tillPos == null) {
            if (travelToRememberedFarm(companion, "prepare_farmland")) {
                return;
            }
            recordFailure(companion, "farm:prepare:no_tillable");
            clear(companion);
            return;
        }

        BlockPos cropPos = tillPos.up();
        if (companion.squaredDistanceTo(cropPos.getX() + 0.5D, cropPos.getY(), cropPos.getZ() + 0.5D) > 6.25D) {
            if (!startFarmTravel(companion, cropPos, "prepare_farmland", 1.0D)) {
                recordFailure(companion, "farm:travel:prepare_farmland:blocked");
                clear(companion);
            }
            return;
        }

        if (!canTillFarmland(companion)) {
            recordFailure(companion, "farm:prepare:no_hoe");
            clear(companion);
            return;
        }
        String waterStatus = hasWaterWithinRange(companion, tillPos, WATER_RANGE)
            ? ""
            : "farm:prepare:water_missing:range=" + WATER_RANGE;

        companion.swingHand(net.minecraft.util.Hand.MAIN_HAND);
        companion.getWorld().setBlockState(tillPos, Blocks.FARMLAND.getDefaultState());
        if (!didPrepareFarmland(companion.getWorld().getBlockState(tillPos))) {
            recordFailure(companion, "farm:prepare:verify_failed");
            clear(companion);
            return;
        }
        // Hoe durability damage (CRITICAL 2)
        net.minecraft.item.ItemStack hoeStack = companion.getMainHandStack();
        if (!hoeStack.isEmpty() && hoeStack.isDamageable()) {
            hoeStack.damage(1, companion, net.minecraft.entity.EquipmentSlot.MAINHAND);
        }

        rememberFarmPoi(companion, tillPos);
        String cropTarget = blankToDash(companion.getBehaviorSettings().getRequestedFarmingTarget());
        String summary = firstNonBlank(
            waterStatus,
            currentFieldCreationStatus(companion, tillPos, companion.getBehaviorSettings().getRequestedFarmingTarget()),
            "farm:prepared:" + cropTarget
        );
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, summary, 3, companion.getWorld().getTime(), tillPos);
        companion.getMemorySystem().recordActionOutcome("farm_prepare", true, companion.getWorld().getTime(), tillPos, summary);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
        updateFarmDialogueReply(companion, "farm.tilled", "dialogue:farm:tilled");
        AiCompanionMod.LOGGER.info("Farming result: prepared farmland at={}, target={}", tillPos.getX() + "," + tillPos.getY() + "," + tillPos.getZ(), cropTarget);
        clear(companion);
    }

    private void tickPlantCrops(CompanionEntity companion) {
        ensurePreferredCropTarget(companion);
        FarmEmergencyHandler.EmergencyLevel emergencyLevel = detectFarmEmergencyLevel(companion);
        String mediumEmergency = emergencyLevel == FarmEmergencyHandler.EmergencyLevel.MEDIUM
            ? this.farmEmergencyHandler.emitEmergencyCode(FarmEmergencyHandler.WATER_OVERFLOW, emergencyLevel)
            : "";
        if (this.farmEmergencyHandler.shouldStopFarming(emergencyLevel)) {
            recordFailure(companion, this.farmEmergencyHandler.emitEmergencyCode(FarmEmergencyHandler.MOB_TRAMPLING, emergencyLevel));
            clear(companion);
            return;
        }
        BlockPos farmlandPos = findNearbyPlantableFarmland(companion);
        if (farmlandPos == null) {
            if (travelToRememberedFarm(companion, "plant_crops")) {
                return;
            }
            BlockPos tillableSoil = findNearbyTillableSoil(companion);
            if (tillableSoil != null) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    firstNonBlank(
                        currentFieldCreationStatus(companion, tillableSoil, companion.getBehaviorSettings().getRequestedFarmingTarget()),
                        currentCreatePlantPipelineStatus(false, true)
                    )
                );
                companion.getBehaviorSettings().setRequestedFarmingAction("prepare_farmland");
                return;
            }
            recordFailure(companion, "farm:plant:no_farmland");
            clear(companion);
            return;
        }

        BlockPos cropPos = farmlandPos.up();
        if (companion.squaredDistanceTo(cropPos.getX() + 0.5D, cropPos.getY(), cropPos.getZ() + 0.5D) > 6.25D) {
            if (!startFarmTravel(companion, cropPos, "plant_crops", 1.0D)) {
                recordFailure(companion, "farm:travel:plant_crops:blocked");
                clear(companion);
            }
            return;
        }

        String target = companion.getBehaviorSettings().getRequestedFarmingTarget();
        int emptyFarmlandCount = countEmptyFarmlandNear(companion, farmlandPos);
        this.inventoryController.extractPlantableCrop(target).ifPresentOrElse(planting -> {
            companion.getWorld().setBlockState(cropPos, planting.cropState());
            if (!didPlantCrop(planting.cropState(), companion.getWorld().getBlockState(cropPos))) {
                recordFailure(companion, "farm:plant:verify_failed");
                clear(companion);
                return;
            }
            companion.swingHand(Hand.MAIN_HAND);
            companion.getWorld().playSound(null, cropPos, SoundEvents.ITEM_CROP_PLANT, SoundCategory.BLOCKS, (float) 1.0D, (float) 1.0D);
            recordFarmEvent("plant", planting.cropType(), 1);

            rememberFarmPoi(companion, farmlandPos);
            registerManagedField(companion, farmlandPos, planting.cropType());
            this.farmingCropDiversifier.recordCrop(planting.cropType());
            recordPlantEvent(planting.cropType());
            recordPlantedTick(planting.cropType(), companion.getWorld().getTime());
            String summary = "farm:planted:" + planting.cropType();
            companion.getMemorySystem().record(MemoryEventType.OBSERVATION, summary, 3, companion.getWorld().getTime(), cropPos);
            companion.getMemorySystem().recordActionOutcome("farm_plant", true, companion.getWorld().getTime(), cropPos, summary);
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
            companion.getMemorySystem().recordActionOutcome("farm_plant_" + planting.cropType(), true, companion.getWorld().getTime(), cropPos, summary);
            int seedCount = this.inventoryController.countMatchingTarget(planting.cropType()) + this.inventoryController.countMatchingTarget(planting.cropType() + "_seed");
            String seedItem = this.autoReplantController.getSeedForCrop(planting.cropType());
            if (!seedItem.isBlank()) {
                this.farmingSeedBank.deposit(seedItem, Math.max(0, seedCount));
            }
            int farmlandCount = countNearbyFarmland(companion, farmlandPos);
            List<BlockPos> expansionPlan = this.autoFieldExpander.planExpansion(farmlandPos, farmSizeWidth(farmlandCount), farmExpansionTargetSize(farmlandCount, needsFoodRestocking(totalTrackedFood(currentFoodInventory()))));
            FarmExpansionPlanner.ExpansionPlan productionPlan = this.farmExpansionPlanner.planExpansion(totalTrackedFood(currentFoodInventory()), TARGET_STOCKPILE);
            String supplyChainStatus = currentSupplyChainStatus(companion, farmlandPos);
            String protectionStatus = currentProtectionStatus(companion, farmlandPos, farmlandCount);
            String seedReserveStatus = currentSeedReserveStatus(planting.cropType(), seedCount);
            String soilStatus = currentSoilStatus(companion, farmlandPos, planting.cropType());
            String seasonStatus = currentSeasonStatus(companion);
            String damageStatus = currentDamageStatus(companion, farmlandPos);
            String repairStatus = currentRepairStatus(companion, farmlandPos, planting.cropType());
            String seedTradeStatus = currentSeedTradeStatus(planting.cropType(), emptyFarmlandCount, cropInventorySnapshot());
            String seedSelectionStatus = currentSeedSelectionStatus(companion, farmlandPos, planting.cropType());
            String layoutStatus = currentLayoutStatus(farmlandPos, farmlandCount);
            String cropSpecialistStatus = currentPlantingSpecialistStatus(planting.cropType(), seedCount, emptyFarmlandCount);
            String plantingPatternStatus = currentPlantingPatternStatus(farmlandPos, farmlandCount, planting.cropType());
            String waterFlowStatus = currentWaterFlowStatus(farmlandCount);
            String createPlantPipelineStatus = currentCreatePlantPipelineStatus(true, seedCount > 0);
            String seedRestockPipelineStatus = currentSeedRestockPipelineStatus(planting.cropType(), emptyFarmlandCount, seedCount, !seedTradeStatus.isBlank());
            FieldBounds fieldBounds = companion.getWorld() instanceof ServerWorld fieldWorld
                ? detectFieldBounds(farmlandPos, fieldWorld)
                : new FieldBounds(farmlandPos, farmlandPos, farmlandCount);
            String rotationPlanningStatus = currentRotationPlanningStatus(
                companion,
                fieldBounds,
                planting.cropType(),
                farmlandPos,
                companion.getWorld().getTime()
            );
            String weatherPrepStatus = currentWeatherPrepStatus(companion, fieldBounds);
            String securityStatus = currentSecurityStatus(companion, fieldBounds);
            String animalProofStatus = currentAnimalProofStatus(companion, fieldBounds);
            String areaOptimizationStatus = currentAreaOptimizationStatus();
            this.farmingJournal.record(companion.getWorld().getTime(), "plant", planting.cropType());
            String journalStatus = this.farmingJournal.emitCode();
            String harvestCalendarStatus = currentHarvestCalendarStatus(companion, planting.cropType(), companion.getWorld().getTime());
            String growthForecastStatus = currentGrowthForecastStatus(companion, cropPos, planting.cropType(), companion.getWorld().getTime());
            String fieldComparisonStatus = currentFieldComparisonStatus(companion, fieldBounds, planting.cropType(), 0);
            String retirementStatus = currentRetirementStatus(companion, fieldBounds, planting.cropType(), 0);
            String accelerationStatus = currentAccelerationStatus(companion, fieldBounds);
            String specialtyStatus = currentSpecialAgricultureStatus(companion, blankToEmpty(target), fieldBounds);
            String healthCheckStatus = currentFarmHealthStatus(
                protectionStatus,
                damageStatus,
                repairStatus,
                securityStatus,
                weatherPrepStatus,
                specialtyStatus
            );
            String managerStatus = currentManagerStatus(
                companion,
                weatherPrepStatus,
                securityStatus,
                animalProofStatus,
                accelerationStatus,
                fieldComparisonStatus,
                retirementStatus,
                specialtyStatus,
                seedSelectionStatus,
                healthCheckStatus
            );
            String nextSummary;
            if (hasSeedShortage(emptyFarmlandCount, seedCount)) {
                nextSummary = !seedRestockPipelineStatus.isBlank()
                    ? seedRestockPipelineStatus
                    : (!seedTradeStatus.isBlank()
                        ? seedTradeStatus
                        : seedShortageStatusCode(planting.cropType(), computeSeedShortage(emptyFarmlandCount, seedCount)));
            } else if (!seedReserveStatus.isBlank()) {
                nextSummary = seedReserveStatus;
            } else if (!supplyChainStatus.isBlank()) {
                nextSummary = supplyChainStatus;
            } else if (!mediumEmergency.isBlank()) {
                nextSummary = mediumEmergency;
            } else if (!protectionStatus.isBlank()) {
                nextSummary = protectionStatus;
            } else if (!damageStatus.isBlank()) {
                nextSummary = damageStatus;
            } else if (!repairStatus.isBlank()) {
                nextSummary = repairStatus;
            } else if (!soilStatus.isBlank()) {
                nextSummary = soilStatus;
            } else if (!seedSelectionStatus.isBlank()) {
                nextSummary = seedSelectionStatus;
            } else if (!rotationPlanningStatus.isBlank()) {
                nextSummary = rotationPlanningStatus;
            } else if (!seasonStatus.isBlank()) {
                nextSummary = seasonStatus;
            } else if (!weatherPrepStatus.isBlank()) {
                nextSummary = weatherPrepStatus;
            } else if (!securityStatus.isBlank()) {
                nextSummary = securityStatus;
            } else if (!animalProofStatus.isBlank()) {
                nextSummary = animalProofStatus;
            } else if (!specialtyStatus.isBlank()) {
                nextSummary = specialtyStatus;
            } else if (!growthForecastStatus.isBlank()) {
                nextSummary = growthForecastStatus;
            } else if (!harvestCalendarStatus.isBlank()) {
                nextSummary = harvestCalendarStatus;
            } else if (!layoutStatus.isBlank()) {
                nextSummary = layoutStatus;
            } else if (!cropSpecialistStatus.isBlank()) {
                nextSummary = cropSpecialistStatus;
            } else if (!plantingPatternStatus.isBlank()) {
                nextSummary = plantingPatternStatus;
            } else if (!waterFlowStatus.isBlank()) {
                nextSummary = waterFlowStatus;
            } else if (!accelerationStatus.isBlank()) {
                nextSummary = accelerationStatus;
            } else if (!fieldComparisonStatus.isBlank()) {
                nextSummary = fieldComparisonStatus;
            } else if (!retirementStatus.isBlank()) {
                nextSummary = retirementStatus;
            } else if (!createPlantPipelineStatus.isBlank()) {
                nextSummary = createPlantPipelineStatus;
            } else if (!areaOptimizationStatus.isBlank()) {
                nextSummary = areaOptimizationStatus;
            } else if (!journalStatus.isBlank()) {
                nextSummary = journalStatus;
            } else if (productionPlan.additionalBlocks() > 0) {
                nextSummary = this.farmExpansionPlanner.emitPlanCode(productionPlan);
            } else if (needsFarmExpansion(expansionPlan.size(), farmlandCount)) {
                nextSummary = farmExpansionStatusCode(expansionPlan.size());
            } else if (!healthCheckStatus.isBlank()) {
                nextSummary = healthCheckStatus;
            } else if (!managerStatus.isBlank()) {
                nextSummary = managerStatus;
            } else if (this.farmingCropDiversifier.getDiversityScore() < FarmingCropDiversifier.DIVERSITY_TARGET) {
                nextSummary = this.farmingCropDiversifier.emitCode();
            } else if (farmlandCount >= 25) {
                nextSummary = this.farmingMultiLevelPlanner.emitCode(this.farmingMultiLevelPlanner.plan(farmlandCount, farmExpansionTargetSize(farmlandCount, true)));
            } else {
                nextSummary = cropSelectionStatusCode(this.cropSelectionAI.recommend(currentFoodInventory(), false));
            }
            companion.getBehaviorSettings().setLastWorkCycleSummary(nextSummary);
            updateFarmDialogueReply(companion, "farm.planted", "dialogue:farm:planted");
            AiCompanionMod.LOGGER.info("Farming result: planted crop at={}, target={}", cropPos.getX() + "," + cropPos.getY() + "," + cropPos.getZ(), planting.cropType());
            clear(companion);
        }, () -> {
            recordFailure(companion, "farm:plant:no_seed");
            clear(companion);
        });
    }

    private void tickHarvestRipe(CompanionEntity companion) {
        ensurePreferredCropTarget(companion);
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            clear(companion);
            return;
        }
        FarmEmergencyHandler.EmergencyLevel emergencyLevel = detectFarmEmergencyLevel(companion);
        if (this.farmEmergencyHandler.shouldStopFarming(emergencyLevel)) {
            recordFailure(companion, this.farmEmergencyHandler.emitEmergencyCode(FarmEmergencyHandler.MOB_TRAMPLING, emergencyLevel));
            clear(companion);
            return;
        }
        String mediumEmergency = emergencyLevel == FarmEmergencyHandler.EmergencyLevel.MEDIUM
            ? this.farmEmergencyHandler.emitEmergencyCode(FarmEmergencyHandler.WATER_OVERFLOW, emergencyLevel)
            : "";
        BlockPos cropPos = findNearbyRipeCrop(companion, companion.getBehaviorSettings().getRequestedFarmingTarget());
        if (cropPos == null) {
            if (travelToRememberedFarm(companion, "harvest_ripe")) {
                return;
            }
            BlockPos growingCropPos = findNearbyGrowingCrop(companion, companion.getBehaviorSettings().getRequestedFarmingTarget());
            if (growingCropPos != null) {
                BlockState growingState = companion.getWorld().getBlockState(growingCropPos);
                if (growingState.getBlock() instanceof CropBlock growingCrop) {
                    String cropType = cropTypeFor(growingState);
                    int age = growingCrop.getAge(growingState);
                    long estimate = estimateTicksToMature(age, this.harvestTimingOptimizer.getMaxAge(cropType), 20L);
                    Long plantedTick = this.plantedTickByCropType.get(normalizeCropType(cropType));
                    FieldBounds growingField = detectFieldBounds(growingCropPos.down(), serverWorld);
                    String status = currentMaturityStatus(serverWorld, growingField);
                    if (status.isBlank()) {
                        status = this.farmingGrowthMonitor.emitCode(
                            growingCropPos,
                            this.farmingGrowthMonitor.getGrowthStage(growingCropPos, serverWorld),
                            this.farmingGrowthMonitor.getMaxStage(growingCropPos, serverWorld)
                        );
                    }
                    String harvestCalendarStatus = currentHarvestCalendarStatus(companion, cropType, companion.getWorld().getTime());
                    String growthForecastStatus = currentGrowthForecastStatus(companion, growingCropPos, cropType, companion.getWorld().getTime());
                    if (!harvestCalendarStatus.isBlank()) {
                        status = harvestCalendarStatus;
                    } else if (!growthForecastStatus.isBlank()) {
                        status = growthForecastStatus;
                    } else if (plantedTick != null && getAverageGrowthTime(cropType) > 0L) {
                        status = this.farmingGrowthPredictor.emitCode(cropType, this.farmingGrowthPredictor.predictHarvestTime(cropType, plantedTick));
                    } else if (estimate > 0L) {
                        status = this.harvestTimingOptimizer.emitCode(cropType, age, estimate);
                    }
                    String growthHarvestPipelineStatus = this.growthHarvestPipeline.emitCode(
                        this.growthHarvestPipeline.stage(true, false),
                        estimate
                    );
                    if (!growthHarvestPipelineStatus.isBlank()) {
                        status = growthHarvestPipelineStatus;
                    }
                    companion.getMemorySystem().record(MemoryEventType.OBSERVATION, status, 2, companion.getWorld().getTime(), growingCropPos);
                    companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, status);
                    companion.getBehaviorSettings().setLastWorkCycleSummary(status);
                    clear(companion);
                    return;
                }
            }
            recordFailure(companion, "farm:harvest:no_ripe_crop");
            clear(companion);
            return;
        }

        if (companion.squaredDistanceTo(cropPos.getX() + 0.5D, cropPos.getY(), cropPos.getZ() + 0.5D) > 6.25D) {
            if (!startFarmTravel(companion, cropPos, "harvest_ripe", 1.0D)) {
                recordFailure(companion, "farm:travel:harvest_ripe:blocked");
                clear(companion);
            }
            return;
        }

        BlockState state = serverWorld.getBlockState(cropPos);
        boolean harvestableSpecial = isHarvestableSpecialBlock(serverWorld, cropPos, state, companion.getBehaviorSettings().getRequestedFarmingTarget());
        if (!harvestableSpecial && (!(state.getBlock() instanceof CropBlock crop) || !crop.isMature(state))) {
            clear(companion);
            return;
        }

        companion.swingHand(Hand.MAIN_HAND);
        serverWorld.setBlockBreakingInfo(companion.getId(), cropPos, 9);
        List<ItemStack> drops = BlockStateUtil.getDroppedStacks(serverWorld, cropPos, state, companion);
        serverWorld.breakBlock(cropPos, false, companion);
        int freeBeforeHarvest = this.inventoryController.estimatedFreeCapacity();
        for (ItemStack drop : drops) {
            this.inventoryController.add(drop);
        }
        int collectedDropCount = collectHarvestDrops(companion, cropPos);
        serverWorld.setBlockBreakingInfo(companion.getId(), cropPos, -1);
        boolean replanted = false;
        boolean missingReplantSeed = false;
        if (!harvestableSpecial
            && companion.getBehaviorSettings().isRequestedFarmingReplant()
            && serverWorld.getBlockState(cropPos.down()).isOf(Blocks.FARMLAND)
            && serverWorld.getBlockState(cropPos).isAir()) {
            String replantTarget = blankToEmpty(companion.getBehaviorSettings().getRequestedFarmingTarget());
            if (replantTarget.isBlank()) {
                replantTarget = harvestedTypeForReplant(state);
            }
            if (!replantTarget.isBlank() && !this.autoReplantController.canReplant(replantTarget, cropInventorySnapshot())) {
                missingReplantSeed = true;
            } else {
                replanted = this.inventoryController.extractPlantableCrop(replantTarget)
                    .map(replant -> {
                        serverWorld.setBlockState(cropPos, replant.cropState());
                        return true;
                    })
                    .orElse(false);
            }
        }
        if (!didVerifyHarvestResult(state, serverWorld.getBlockState(cropPos), replanted)) {
            recordFailure(companion, "farm:harvest:verify_failed");
            clear(companion);
            return;
        }

        String harvestedType = cropTypeFor(state);
        rememberFarmPoi(companion, cropPos.down());
        recordHarvestTick(harvestedType, companion.getWorld().getTime(), companion.getMemorySystem());
        FieldBounds fieldBounds = detectFieldBounds(cropPos.down(), serverWorld);
        this.farmingCropRotation.recordHarvest(fieldRotationId(fieldBounds), harvestedType);
        this.farmingFieldManager.markHarvest(fieldBounds, companion.getWorld().getTime());
        int harvestedCount = Math.max(1, drops.stream().mapToInt(ItemStack::getCount).sum());
        recordYield(harvestedType, harvestedCount, companion.getMemorySystem());
        recordFarmEvent("harvest", harvestedType, harvestedCount);
        this.farmingStatsCollector.recordHarvest(harvestedType, harvestedCount);
        String harvestedSeedItem = this.autoReplantController.getSeedForCrop(harvestedType);
        if (!harvestedSeedItem.isBlank()) {
            this.farmingSeedBank.deposit(harvestedSeedItem, cropInventorySnapshot().getOrDefault(harvestedSeedItem, 0));
        }
        this.farmEfficiencyDashboard.recordHarvest(harvestedType, harvestedCount, companion.getWorld().getTime());
        String summary = "farm:harvested:" + harvestedType;
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, summary, 3, companion.getWorld().getTime(), cropPos);
        companion.getMemorySystem().recordActionOutcome("farm_harvest", true, companion.getWorld().getTime(), cropPos, summary);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getMemorySystem().recordActionOutcome("farm_harvest_" + harvestedType, true, companion.getWorld().getTime(), cropPos, summary);

        String nextAction = autoChainAction("harvest_ripe", hasSeedsForCrop(harvestedType), false);
        if (!nextAction.isBlank()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(farmChainStatusCode("harvest_ripe", nextAction));
            companion.getBehaviorSettings().setRequestedFarmingAction(nextAction);
            return;
        }

        int wheatCount = this.inventoryController.countMatchingTarget("wheat");
        String foodPlanningStatus = foodPlanningStatus(
            currentFoodInventory(),
            DEFAULT_DAILY_CONSUMPTION,
            true,
            false,
            !companion.getBehaviorSettings().getRequestedFarmingAction().isBlank()
        );
        FarmEfficiencyDashboard.FarmStats stats = this.farmEfficiencyDashboard.getEfficiency();
        String rotationTarget = this.cropRotationScheduler.getNextCrop(harvestedType);
        String rotationPlanningStatus = currentRotationPlanningStatus(
            companion,
            fieldBounds,
            harvestedType,
            cropPos.down(),
            companion.getWorld().getTime()
        );
        String automationStatus = shouldRotateFarm("harvest_ripe", true)
            ? (!rotationPlanningStatus.isBlank() ? rotationPlanningStatus : farmRotationStatusCode(rotationTarget))
            : this.farmEfficiencyDashboard.toStatusCode(stats);
        int totalHarvest = totalRecordedHarvest();
        String foodSecurityStatus = currentFoodSecurityStatus();
        String cookingStatus = currentCookingStatus();
        String replantStatus = missingReplantSeed
            ? this.autoReplantController.noSeedsCode(harvestedType)
            : (replanted ? this.autoReplantController.emitCode(harvestedType, 1) : "");
        String statsStatus = this.farmingStatsCollector.emitCode(harvestedType);
        String fertilizerStatus = this.farmingFertilizer.shouldCompost(harvestedType, harvestedCount)
            ? this.farmingFertilizer.emitCode(harvestedType, this.farmingFertilizer.compost(harvestedType, harvestedCount))
            : "";
        String sortedHarvestStatus = sortedHarvestStatus(drops);
        String weedStatus = currentWeedStatus(companion, fieldBounds);
        String maturityStatus = currentMaturityStatus(serverWorld, fieldBounds);
        String yieldPredictStatus = this.farmingYieldPredictor.emitCode(harvestedType, this.farmingYieldPredictor.predictYield(fieldBounds, harvestedType));
        String damageStatus = currentDamageStatus(serverWorld, fieldBounds);
        String repairStatus = currentRepairStatus(serverWorld, fieldBounds, harvestedType);
        String farmReportStatus = this.farmReportGenerator.toFarmingStatusCode(
            this.farmReportGenerator.generateFarming(this.farmingFieldManager.getManagedFields(), totalHarvest, (int) stats.harvestPerHour())
        );
        String priceStatus = this.farmingTradePrice.getPrice(harvestedType)
            .map(ratio -> this.farmingTradePrice.emitCode(harvestedType, ratio))
            .orElse("");
        String riskStatus = currentCropRiskStatus(serverWorld, fieldBounds);
        String lightingStatus = currentLightingStatus(serverWorld, fieldBounds);
        String cropSpecialistStatus = currentHarvestSpecialistStatus(harvestedType, drops, fieldBounds, serverWorld);
        String soilRecoveryStatus = currentSoilRecoveryStatus(serverWorld.getBlockState(cropPos.down()));
        String surplusStorageStatus = currentSurplusStorageStatus(companion, harvestedType, harvestedCount);
        String patrolStatus = currentPatrolStatus(companion, damageStatus, riskStatus, lightingStatus);
        String harvestStoragePipelineStatus = currentHarvestStoragePipelineStatus(sortedHarvestStatus, surplusStorageStatus);
        String surplusTradePipelineStatus = currentSurplusTradePipelineStatus(harvestedType, harvestedCount, shouldStartEmeraldCycle(wheatCount, EMERALD_CYCLE_WHEAT_THRESHOLD, true));
        String fieldComparisonStatus = currentFieldComparisonStatus(companion, fieldBounds, harvestedType, harvestedCount);
        String retirementStatus = currentRetirementStatus(companion, fieldBounds, harvestedType, harvestedCount);
        String accelerationStatus = currentAccelerationStatus(companion, fieldBounds);
        String securityStatus = currentSecurityStatus(companion, fieldBounds);
        int compostProduced = this.farmingCompostManager.produce(countWeeds(companion, fieldBounds), harvestedCount);
        String compostStatus = compostProduced > 0 ? this.farmingCompostManager.emitCode(compostProduced) : "";
        String weatherPrepStatus = currentWeatherPrepStatus(companion, fieldBounds);
        String animalProofStatus = currentAnimalProofStatus(companion, fieldBounds);
        String specialtyStatus = currentSpecialAgricultureStatus(
            companion,
            blankToEmpty(companion.getBehaviorSettings().getRequestedFarmingTarget()).isBlank()
                ? harvestedType
                : companion.getBehaviorSettings().getRequestedFarmingTarget(),
            fieldBounds
        );
        String pickupStatus = collectedDropCount > 0 ? "farm:harvest:pickup=" + collectedDropCount + ":range=" + HARVEST_PICKUP_RANGE : "";
        String inventoryPressureStatus = freeBeforeHarvest <= 0 ? "farm:harvest:inventory_full" : "";
        this.farmingJournal.record(companion.getWorld().getTime(), "harvest", harvestedType);
        String journalStatus = this.farmingJournal.emitCode();
        String areaOptimizationStatus = currentAreaOptimizationStatus();
        String healthCheckStatus = currentFarmHealthStatus(
            damageStatus,
            repairStatus,
            riskStatus,
            lightingStatus,
            securityStatus,
            specialtyStatus
        );
        String managerStatus = currentManagerStatus(
            companion,
            weatherPrepStatus,
            securityStatus,
            compostStatus,
            animalProofStatus,
            accelerationStatus,
            retirementStatus,
            specialtyStatus,
            healthCheckStatus
        );
        String harvestSummary;
        if (this.harvestCelebration.checkCelebration(totalHarvest)) {
            harvestSummary = this.harvestCelebration.emitCelebrationCode(totalHarvest, harvestedType);
        } else if (!foodSecurityStatus.isBlank()) {
            harvestSummary = foodSecurityStatus;
        } else if (!cookingStatus.isBlank()) {
            harvestSummary = cookingStatus;
        } else if (!replantStatus.isBlank()) {
            harvestSummary = replantStatus;
        } else if (!pickupStatus.isBlank()) {
            harvestSummary = pickupStatus;
        } else if (!inventoryPressureStatus.isBlank()) {
            harvestSummary = inventoryPressureStatus;
        } else if (shouldStartEmeraldCycle(wheatCount, EMERALD_CYCLE_WHEAT_THRESHOLD, true)) {
            harvestSummary = this.farmingEmeraldCycle.emitCode(this.farmingEmeraldCycle.selectBestCrop());
        } else if (!foodPlanningStatus.isBlank()) {
            harvestSummary = foodPlanningStatus;
        } else if (!mediumEmergency.isBlank()) {
            harvestSummary = mediumEmergency;
        } else if (!damageStatus.isBlank()) {
            harvestSummary = damageStatus;
        } else if (!repairStatus.isBlank()) {
            harvestSummary = repairStatus;
        } else if (!riskStatus.isBlank()) {
            harvestSummary = riskStatus;
        } else if (!lightingStatus.isBlank()) {
            harvestSummary = lightingStatus;
        } else if (!weatherPrepStatus.isBlank()) {
            harvestSummary = weatherPrepStatus;
        } else if (!securityStatus.isBlank()) {
            harvestSummary = securityStatus;
        } else if (!animalProofStatus.isBlank()) {
            harvestSummary = animalProofStatus;
        } else if (!specialtyStatus.isBlank()) {
            harvestSummary = specialtyStatus;
        } else if (!cropSpecialistStatus.isBlank()) {
            harvestSummary = cropSpecialistStatus;
        } else if (!soilRecoveryStatus.isBlank()) {
            harvestSummary = soilRecoveryStatus;
        } else if (!surplusStorageStatus.isBlank()) {
            harvestSummary = surplusStorageStatus;
        } else if (!patrolStatus.isBlank()) {
            harvestSummary = patrolStatus;
        } else if (!fieldComparisonStatus.isBlank()) {
            harvestSummary = fieldComparisonStatus;
        } else if (!retirementStatus.isBlank()) {
            harvestSummary = retirementStatus;
        } else if (!accelerationStatus.isBlank()) {
            harvestSummary = accelerationStatus;
        } else if (!compostStatus.isBlank()) {
            harvestSummary = compostStatus;
        } else if (!harvestStoragePipelineStatus.isBlank()) {
            harvestSummary = harvestStoragePipelineStatus;
        } else if (!surplusTradePipelineStatus.isBlank()) {
            harvestSummary = surplusTradePipelineStatus;
        } else if (!weedStatus.isBlank()) {
            harvestSummary = weedStatus;
        } else if (!fertilizerStatus.isBlank()) {
            harvestSummary = fertilizerStatus;
        } else if (!maturityStatus.isBlank()) {
            harvestSummary = maturityStatus;
        } else if (!yieldPredictStatus.isBlank()) {
            harvestSummary = yieldPredictStatus;
        } else if (!priceStatus.isBlank()) {
            harvestSummary = priceStatus;
        } else if (!farmReportStatus.isBlank()) {
            harvestSummary = farmReportStatus;
        } else if (!areaOptimizationStatus.isBlank()) {
            harvestSummary = areaOptimizationStatus;
        } else if (!journalStatus.isBlank()) {
            harvestSummary = journalStatus;
        } else if (!healthCheckStatus.isBlank()) {
            harvestSummary = healthCheckStatus;
        } else if (!managerStatus.isBlank()) {
            harvestSummary = managerStatus;
        } else if (!sortedHarvestStatus.isBlank()) {
            harvestSummary = sortedHarvestStatus;
        } else if (!statsStatus.isBlank()) {
            harvestSummary = statsStatus;
        } else {
            harvestSummary = automationStatus;
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary(harvestSummary);
        updateFarmDialogueReply(companion, "farm.harvested", "dialogue:farm:harvested");
        AiCompanionMod.LOGGER.info("Farming result: harvested ripe crop at={}, target={}", cropPos.getX() + "," + cropPos.getY() + "," + cropPos.getZ(), blankToDash(companion.getBehaviorSettings().getRequestedFarmingTarget()));
        clear(companion);
    }

    private BlockPos findNearbyTillableSoil(CompanionEntity companion) {
        BlockPos center = companion.getBlockPos();
        BlockPos remembered = rememberedFarmAnchor(companion, center);
        if (remembered != null) {
            for (BlockPos pos : BlockPos.iterate(remembered.add(-3, -1, -3), remembered.add(3, 1, 3))) {
                if (isTillableSoil(companion, pos)) {
                    return pos.toImmutable();
                }
            }
        }
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 1, 4))) {
            if (isTillableSoil(companion, pos)) {
                return pos.toImmutable();
            }
        }
        return null;
    }

    private boolean isTillableSoil(CompanionEntity companion, BlockPos pos) {
        BlockState state = companion.getWorld().getBlockState(pos);
        if (!(state.isOf(Blocks.DIRT) || state.isOf(Blocks.GRASS_BLOCK) || state.isOf(Blocks.DIRT_PATH))) {
            return false;
        }
        return companion.getWorld().getBlockState(pos.up()).isAir() && hasBlockLineOfSight(companion, pos.up());
    }

    private boolean canTillFarmland(CompanionEntity companion) {
        if (companion.getMainHandStack().getItem().toString().contains("hoe") || companion.getOffHandStack().getItem().toString().contains("hoe")) {
            return true;
        }
        return this.inventoryController.extractEquipment("hoe")
            .map(equipped -> {
                this.inventoryController.returnStack(equipped.stack());
                return true;
            })
            .orElse(false);
    }

    private BlockPos findNearbyPlantableFarmland(CompanionEntity companion) {
        BlockPos center = companion.getBlockPos();
        BlockPos remembered = rememberedFarmAnchor(companion, center);
        if (remembered != null) {
            for (BlockPos pos : BlockPos.iterate(remembered.add(-3, -1, -3), remembered.add(3, 1, 3))) {
                if (companion.getWorld().getBlockState(pos).isOf(Blocks.FARMLAND)
                    && companion.getWorld().getBlockState(pos.up()).isAir()
                    && hasBlockLineOfSight(companion, pos.up())) {
                    return pos.toImmutable();
                }
            }
        }
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 1, 4))) {
            if (companion.getWorld().getBlockState(pos).isOf(Blocks.FARMLAND)
                && companion.getWorld().getBlockState(pos.up()).isAir()
                && hasBlockLineOfSight(companion, pos.up())) {
                return pos.toImmutable();
            }
        }
        return null;
    }

    private BlockPos findNearbyRipeCrop(CompanionEntity companion, String target) {
        List<BlockPos> maturePositions = new ArrayList<>();
        BlockPos center = companion.getBlockPos();
        BlockPos remembered = rememberedFarmAnchor(companion, center);
        if (remembered != null) {
            collectRipeCropPositions(companion, remembered.add(-3, -1, -3), remembered.add(3, 2, 3), target, maturePositions);
        }
        collectRipeCropPositions(companion, center.add(-4, -1, -4), center.add(4, 2, 4), target, maturePositions);
        return selectNearestMatureCrop(maturePositions, center);
    }

    private void collectRipeCropPositions(CompanionEntity companion, BlockPos min, BlockPos max, String target, Collection<BlockPos> maturePositions) {
        for (BlockPos pos : BlockPos.iterate(min, max)) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (isHarvestableSpecialBlock(companion.getWorld(), pos, state, target)) {
                if (hasBlockLineOfSight(companion, pos)) {
                    maturePositions.add(pos.toImmutable());
                }
                continue;
            }
            if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMature(state) || !matchesCropTarget(state, target)) {
                continue;
            }
            if (hasBlockLineOfSight(companion, pos)) {
                maturePositions.add(pos.toImmutable());
            }
        }
    }

    private BlockPos rememberedFarmAnchor(CompanionEntity companion, BlockPos center) {
        List<PointOfInterestMemory> farmPois = companion.getMemorySystem().findPointsOfInterest("farm");
        if (farmPois.isEmpty()) {
            return null;
        }
        BlockPos prioritized = prioritizedFarmPoi(farmPois, center);
        if (prioritized != null && prioritized.isWithinDistance(center, 16.0D)) {
            return prioritized.toImmutable();
        }
        BlockPos selected = selectNextFarmPoi(farmPois);
        if (selected != null && selected.isWithinDistance(center, 16.0D)) {
            return selected.toImmutable();
        }
        return farmPois.stream()
            .filter(poi -> poi.position().isWithinDistance(center, 16.0D))
            .map(poi -> poi.position().toImmutable())
            .findFirst()
            .orElse(null);
    }

    private boolean travelToRememberedFarm(CompanionEntity companion, String action) {
        if (companion == null || companion.getWorld() == null) {
            return false;
        }
        BlockPos currentPos = companion.getBlockPos();
        BlockPos anchor = nearestRememberedFarmAnchor(companion, currentPos);
        if (anchor == null || currentPos.isWithinDistance(anchor, 8.0D)) {
            return false;
        }
        boolean started = startFarmTravel(companion, anchor, action, 1.0D);
        if (!started) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("farm:search:blocked:action=" + action + ":target=" + formatPos(anchor));
        }
        return true;
    }

    private BlockPos nearestRememberedFarmAnchor(CompanionEntity companion, BlockPos center) {
        if (companion == null || companion.getMemorySystem() == null || center == null) {
            return null;
        }
        return companion.getMemorySystem().findPointsOfInterest("farm").stream()
            .map(PointOfInterestMemory::position)
            .filter(pos -> pos != null && pos.isWithinDistance(center, FARM_SEARCH_RADIUS))
            .min(Comparator.comparingDouble(center::getSquaredDistance))
            .map(BlockPos::toImmutable)
            .orElse(null);
    }

    private BlockPos prioritizedFarmPoi(List<PointOfInterestMemory> farmPois, BlockPos companionPos) {
        if (farmPois == null || farmPois.isEmpty()) {
            return null;
        }
        Map<BlockPos, FieldBounds> fieldByAnchor = new LinkedHashMap<>();
        for (PointOfInterestMemory farmPoi : farmPois) {
            BlockPos position = farmPoi.position().toImmutable();
            fieldByAnchor.put(position, new FieldBounds(position, position, 1));
        }
        return this.farmingFieldPrioritizer.prioritize(new ArrayList<>(fieldByAnchor.values()), companionPos).stream()
            .map(FieldBounds::min)
            .findFirst()
            .orElse(null);
    }

    private boolean matchesCropTarget(BlockState state, String target) {
        if (target == null || target.isBlank() || "crop".equals(target) || "seed".equals(target) || "wheat_seed".equals(target)) {
            return true;
        }
        if (state.isOf(Blocks.WHEAT)) {
            return "wheat".equals(target);
        }
        if (state.isOf(Blocks.CARROTS)) {
            return "carrot".equals(target);
        }
        if (state.isOf(Blocks.POTATOES)) {
            return "potato".equals(target);
        }
        if (state.isOf(Blocks.BEETROOTS)) {
            return "beetroot".equals(target);
        }
        if (state.isOf(Blocks.MELON)) {
            return "melon".equals(target);
        }
        if (state.isOf(Blocks.PUMPKIN)) {
            return "pumpkin".equals(target);
        }
        if (state.isOf(Blocks.SUGAR_CANE)) {
            return "sugar_cane".equals(target);
        }
        if (state.isOf(Blocks.CACTUS)) {
            return "cactus".equals(target);
        }
        if (state.isOf(Blocks.COCOA)) {
            return "cocoa".equals(target);
        }
        if (state.isOf(Blocks.NETHER_WART)) {
            return "nether_wart".equals(target);
        }
        return false;
    }

    private void recordFailure(CompanionEntity companion, String summary) {
        companion.getMemorySystem().record(MemoryEventType.OBSERVATION, summary, 2, companion.getWorld().getTime(), companion.getBlockPos());
        companion.getMemorySystem().recordActionOutcome("farm_action", false, companion.getWorld().getTime(), companion.getBlockPos(), summary);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
        updateFarmFailureDialogueReply(companion, summary);
        companion.getMemorySystem().setActionCooldown("farm_action", companion.getWorld().getTime() + 160L);
    }

    private void updateFarmDialogueReply(CompanionEntity companion, String key, String fallback) {
        if (companion == null || companion.getBehaviorSettings() == null || key == null || key.isBlank()) {
            return;
        }
        companion.getBehaviorSettings().setLastDialogueReply(ResponseTemplateLoader.get(key, fallback == null || fallback.isBlank() ? key : fallback));
    }

    private void updateFarmFailureDialogueReply(CompanionEntity companion, String summary) {
        String normalized = blankToEmpty(summary);
        if (normalized.isBlank()) {
            return;
        }
        if (normalized.contains("no_hoe")) {
            updateFarmDialogueReply(companion, "farm.no_hoe", "dialogue:farm:no_hoe");
        } else if (normalized.contains("no_seed")) {
            updateFarmDialogueReply(companion, "farm.no_seeds", "dialogue:farm:no_seeds");
        } else if (normalized.contains("no_farmland") || normalized.contains("no_tillable")) {
            updateFarmDialogueReply(companion, "farm.no_farmland", "dialogue:farm:no_farmland");
        } else if (normalized.contains("no_ripe_crop")) {
            updateFarmDialogueReply(companion, "farm.nothing_to_harvest", "dialogue:farm:nothing_to_harvest");
        } else if (normalized.contains("water_missing")) {
            updateFarmDialogueReply(companion, "farm.no_water_nearby", "dialogue:farm:no_water_nearby");
        } else if (normalized.contains("no_fence_material")) {
            updateFarmDialogueReply(companion, "farm.no_fence_material", "dialogue:farm:no_fence_material");
        }
    }

    static boolean didPrepareFarmland(BlockState state) {
        return state != null && state.isOf(Blocks.FARMLAND);
    }

    static boolean didPlantCrop(BlockState expected, BlockState actual) {
        return expected != null && actual != null && actual.isOf(expected.getBlock());
    }

    static boolean didVerifyHarvestResult(BlockState beforeState, BlockState afterState, boolean replanted) {
        if (beforeState == null || afterState == null) {
            return false;
        }
        if (isSpecialHarvestBlock(beforeState)) {
            return afterState.isAir() || !afterState.isOf(beforeState.getBlock());
        }
        if (!(beforeState.getBlock() instanceof CropBlock crop) || !crop.isMature(beforeState)) {
            return false;
        }
        return replanted
            ? afterState.getBlock() instanceof CropBlock && !afterState.isAir()
            : !afterState.isOf(beforeState.getBlock());
    }

    private void clear(CompanionEntity companion) {
        companion.getBehaviorSettings().setRequestedFarmingAction("");
        companion.getBehaviorSettings().setRequestedFarmingTarget("");
        companion.getBehaviorSettings().setRequestedFarmingReplant(false);
        companion.getBehaviorSettings().setCurrentDirective(companion.getBehaviorSettings().resolvePostTaskDirective(companion.getPerceptionSnapshot().isOwnerFarAway()));
    }

    private String blankToDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private static final class BlockStateUtil {
        private static List<ItemStack> getDroppedStacks(ServerWorld world, BlockPos pos, BlockState state, CompanionEntity companion) {
            return net.minecraft.block.Block.getDroppedStacks(state, world, pos, null, companion, ItemStack.EMPTY);
        }
    }

    private void ensurePreferredCropTarget(CompanionEntity companion) {
        if (!companion.getBehaviorSettings().getRequestedFarmingTarget().isBlank()) {
            return;
        }
        String preferred = preferredCropType(companion);
        if (!preferred.isBlank()) {
            companion.getBehaviorSettings().setRequestedFarmingTarget(preferred);
        }
    }

    private String preferredCropType(CompanionEntity companion) {
        return CROP_ROTATION_ORDER.stream()
            .max(Comparator.comparingDouble(crop -> preferredCropScore(companion, crop)))
            .orElse("");
    }

    private double preferredCropScore(CompanionEntity companion, String crop) {
        double memoryScore = companion.getMemorySystem().getActionOutcome("farm_harvest_" + crop).successRate()
            + companion.getMemorySystem().getActionOutcome("farm_plant_" + crop).successRate();
        double inventoryBias = crop.equals(this.inventoryController.preferredPlantingTarget()) ? 0.35D : 0.0D;
        double settledBias = "settled".equals(companion.getHabitAnalyzer().snapshot().homeStyle()) ? 0.1D : 0.0D;
        return memoryScore + inventoryBias + settledBias;
    }

    private String cropTypeFor(BlockState state) {
        if (state.isOf(Blocks.WHEAT)) {
            return "wheat";
        }
        if (state.isOf(Blocks.CARROTS)) {
            return "carrot";
        }
        if (state.isOf(Blocks.POTATOES)) {
            return "potato";
        }
        if (state.isOf(Blocks.BEETROOTS)) {
            return "beetroot";
        }
        if (state.isOf(Blocks.MELON)) {
            return "melon";
        }
        if (state.isOf(Blocks.PUMPKIN)) {
            return "pumpkin";
        }
        if (state.isOf(Blocks.SUGAR_CANE)) {
            return "sugar_cane";
        }
        if (state.isOf(Blocks.CACTUS)) {
            return "cactus";
        }
        if (state.isOf(Blocks.COCOA)) {
            return "cocoa";
        }
        if (state.isOf(Blocks.NETHER_WART)) {
            return "nether_wart";
        }
        return "crop";
    }

    private boolean isHarvestableSpecialBlock(WorldView world, BlockPos pos, BlockState state, String target) {
        if (world == null || pos == null || state == null) {
            return false;
        }
        if (!targetMatchesSpecial(target, cropTypeFor(state))) {
            return false;
        }
        if (state.isOf(Blocks.MELON) || state.isOf(Blocks.PUMPKIN)) {
            return true;
        }
        if (state.isOf(Blocks.SUGAR_CANE) || state.isOf(Blocks.CACTUS)) {
            return world.getBlockState(pos.down()).isOf(state.getBlock());
        }
        if (state.isOf(Blocks.COCOA)) {
            return state.contains(Properties.AGE_2) && state.get(Properties.AGE_2) >= 2;
        }
        if (state.isOf(Blocks.NETHER_WART)) {
            return state.contains(Properties.AGE_3) && state.get(Properties.AGE_3) >= 3;
        }
        return false;
    }

    private boolean targetMatchesSpecial(String target, String cropType) {
        return target == null || target.isBlank() || "crop".equals(target) || normalizeCropType(target).equals(normalizeCropType(cropType));
    }

    private static boolean isSpecialHarvestBlock(BlockState state) {
        return state != null
            && (state.isOf(Blocks.MELON)
            || state.isOf(Blocks.PUMPKIN)
            || state.isOf(Blocks.SUGAR_CANE)
            || state.isOf(Blocks.CACTUS)
            || state.isOf(Blocks.COCOA)
            || state.isOf(Blocks.NETHER_WART));
    }

    void recordPlantedTick(String cropType, long gameTick) {
        if (cropType == null || cropType.isBlank()) {
            return;
        }
        this.plantedTickByCropType.put(normalizeCropType(cropType), gameTick);
    }

    void recordHarvestTick(String cropType, long gameTick, MemorySystem memory) {
        String normalized = normalizeCropType(cropType);
        Long plantedTick = this.plantedTickByCropType.get(normalized);
        if (plantedTick == null || gameTick < plantedTick) {
            return;
        }
        long duration = gameTick - plantedTick;
        recordGrowthTime(normalized, duration);
        if (memory != null) {
            memory.recordActionOutcome(growthRecordOutcomeKey(normalized), true, gameTick, null, String.valueOf(duration));
        }
    }

    void recordGrowthTime(String cropType, long ticks) {
        String normalized = normalizeCropType(cropType);
        Deque<Long> history = this.growthDurationHistory.computeIfAbsent(normalized, ignored -> new ArrayDeque<>());
        history.addLast(Math.max(0L, ticks));
        while (history.size() > GROWTH_SAMPLE_SIZE) {
            history.removeFirst();
        }
        this.farmingGrowthPredictor.recordAverage(normalized, computeAverageGrowthDuration(history));
    }

    long getAverageGrowthTime(String cropType) {
        return computeAverageGrowthDuration(this.growthDurationHistory.get(normalizeCropType(cropType)));
    }

    static long computeAverageGrowthDuration(Deque<Long> history) {
        if (history == null || history.isEmpty()) {
            return 0L;
        }
        return Math.round(history.stream().mapToLong(Long::longValue).average().orElse(0.0D));
    }

    static String growthRecordOutcomeKey(String cropType) {
        return "farm_growth_" + normalizeCropType(cropType);
    }

    static int countConnectedFarmland(BlockPos start, WorldView world, int maxRadius) {
        if (start == null || world == null || maxRadius < 0 || !world.getBlockState(start).isOf(Blocks.FARMLAND)) {
            return 0;
        }
        Set<BlockPos> visited = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start.toImmutable());
        while (!queue.isEmpty()) {
            BlockPos current = queue.removeFirst();
            if (!visited.add(current)) {
                continue;
            }
            for (BlockPos next : List.of(current.north(), current.south(), current.east(), current.west())) {
                if (visited.contains(next) || !next.isWithinDistance(start, maxRadius) || !world.getBlockState(next).isOf(Blocks.FARMLAND)) {
                    continue;
                }
                queue.addLast(next.toImmutable());
            }
        }
        return visited.size();
    }

    static String classifyFarmSize(int farmlandCount) {
        if (farmlandCount < FARM_SIZE_SMALL_THRESHOLD) {
            return "small";
        }
        if (farmlandCount >= FARM_SIZE_LARGE_THRESHOLD) {
            return "large";
        }
        return "medium";
    }

    BlockPos selectNextFarmPoi(List<PointOfInterestMemory> farmPois) {
        if (farmPois == null || farmPois.isEmpty()) {
            return null;
        }
        List<PointOfInterestMemory> sorted = farmPois.stream()
            .sorted(Comparator.comparingLong(PointOfInterestMemory::lastSeenGameTime).thenComparing(PointOfInterestMemory::label))
            .toList();
        int index = Math.floorMod(this.currentFarmPoiIndex, sorted.size());
        BlockPos selected = sorted.get(index).position();
        this.currentFarmPoiIndex = nextFarmPoiIndex(index, sorted.size());
        return selected;
    }

    static int nextFarmPoiIndex(int currentIndex, int totalCount) {
        if (totalCount <= 0) {
            return 0;
        }
        return (Math.floorMod(currentIndex, totalCount) + 1) % totalCount;
    }

    static boolean shouldRotateFarm(String currentAction, boolean harvestComplete) {
        return "harvest_ripe".equals(currentAction) && harvestComplete;
    }

    static boolean hasBoneMeal(InventoryController inventoryController) {
        return inventoryController != null && inventoryController.countMatchingTarget("bone_meal") > 0;
    }

    static boolean shouldUseBoneMeal(boolean hasBoneMeal, boolean cropIsGrowing, boolean cropIsMature) {
        return hasBoneMeal && cropIsGrowing && !cropIsMature;
    }

    void tickBoneMealApplication(CompanionEntity companion) {
        if (companion == null || !hasBoneMeal(this.inventoryController)) {
            return;
        }
        int boneMealStock = this.inventoryController.countMatchingTarget("bone_meal");
        if (!this.farmingBoneMealController.canUseBoneMeal(boneMealStock)) {
            return;
        }
        long gameTime = companion.getWorld().getTime();
        if (gameTime - this.lastBoneMealTick < BONEMEAL_USE_INTERVAL_TICKS) {
            return;
        }
        BlockPos center = companion.getBlockPos();
        Map<BlockPos, Integer> ageByPos = new LinkedHashMap<>();
        Map<BlockPos, Integer> maxAgeByPos = new LinkedHashMap<>();
        for (BlockPos pos : BlockPos.iterate(center.add(-3, -1, -3), center.add(3, 2, 3))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (!(state.getBlock() instanceof CropBlock crop)) {
                continue;
            }
            ageByPos.put(pos.toImmutable(), crop.getAge(state));
            maxAgeByPos.put(pos.toImmutable(), crop.getMaxAge());
        }
        BlockPos target = this.farmingBoneMealController.selectLowestMaturityCrop(ageByPos, maxAgeByPos);
        if (target == null) {
            return;
        }
        BlockState state = companion.getWorld().getBlockState(target);
        if (!(state.getBlock() instanceof CropBlock crop)) {
            return;
        }
        Map<BlockPos, String> cropTypeByPos = new LinkedHashMap<>();
        for (Map.Entry<BlockPos, Integer> entry : ageByPos.entrySet()) {
            BlockState cropState = companion.getWorld().getBlockState(entry.getKey());
            cropTypeByPos.put(entry.getKey(), cropTypeFor(cropState));
        }
        FarmingBoneMealOptimizer.BoneMealPlan boneMealPlan = this.farmingBoneMealOptimizer.plan(
            ageByPos,
            maxAgeByPos,
            cropTypeByPos,
            boneMealStock,
            this.farmingGrowthPredictor
        );
        target = boneMealPlan.useNow() ? boneMealPlan.targetPos() : null;
        if (target == null) {
            return;
        }
        state = companion.getWorld().getBlockState(target);
        if (!(state.getBlock() instanceof CropBlock targetCrop)) {
            return;
        }
        if (boneMealPlan.useNow() && this.farmingBoneMealController.shouldUseBoneMealOnStage(targetCrop.getAge(state), targetCrop.getMaxAge(), boneMealStock, 0)) {
            if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
                return;
            }
            // Consume one bone meal from inventory
            List<ItemStack> boneMealStacks = this.inventoryController.extractMatchingStacks("bone_meal", 1);
            if (boneMealStacks.isEmpty()) {
                return;
            }
            // Apply bone meal growth: advance crop age by random 2-5 stages (vanilla behavior)
            try {
                int currentAge = targetCrop.getAge(state);
                int maxAge = targetCrop.getMaxAge();
                int growth = Math.min(maxAge - currentAge, 2 + serverWorld.getRandom().nextInt(4));
                if (growth > 0) {
                    BlockState grownState = targetCrop.withAge(currentAge + growth);
                    serverWorld.setBlockState(target, grownState);
                }
                // Play bone meal particle and sound effects
                serverWorld.syncWorldEvent(2005, target, 0);
                companion.swingHand(Hand.MAIN_HAND);
            } catch (Exception e) {
                AiCompanionMod.LOGGER.warn("Failed to apply bone meal at {}: {}", target, e.getMessage());
            }
            this.lastBoneMealTick = gameTime;
            companion.getBehaviorSettings().setLastWorkCycleSummary(this.farmingBoneMealOptimizer.emitCode(boneMealPlan));
        }
    }

    private void updateV3FarmingSummary(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }
        String integrityStatus = validateManagedFields(serverWorld, companion.getWorld().getTime());
        Map<BlockPos, Integer> growthSnapshot = this.farmingGrowthMonitor.monitorGrowthStages(
            companion.getBlockPos().add(-2, -1, -2),
            companion.getBlockPos().add(2, 1, 2),
            serverWorld
        );
        FarmingIntegratorTick.FarmingTickSummary tickSummary = this.farmingIntegratorTick.tick(
            companion.getWorld().getTime(),
            growthSnapshot,
            0,
            this.farmingFieldManager.getManagedFields().stream().map(field -> field.cropType()).toList()
        );
        if (!tickSummary.executed()) {
            if (!integrityStatus.isBlank()) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(integrityStatus);
            }
            return;
        }
        String fieldCreationStatus = managedFieldCount() == 0
            ? currentFieldCreationStatus(companion, companion.getBlockPos(), companion.getBehaviorSettings().getRequestedFarmingTarget())
            : "";
        String harvestCalendarStatus = managedFieldCount() > 0
            ? currentHarvestCalendarStatus(companion, companion.getBehaviorSettings().getRequestedFarmingTarget(), companion.getWorld().getTime())
            : "";
        String animalStatus = notifyAnimalController();
        String tradeStatus = notifyTradeController();
        String utilityStatus = this.utilityTaskController == null
            ? ""
            : this.utilityTaskController.receiveFarmingSignal(this.farmingFieldManager.getManagedFields().size(), totalTrackedFood(currentFoodInventory()));
        if (!integrityStatus.isBlank()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(integrityStatus);
        } else if (!fieldCreationStatus.isBlank()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(fieldCreationStatus);
        } else if (!harvestCalendarStatus.isBlank()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(harvestCalendarStatus);
        } else if (!tradeStatus.isBlank()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(tradeStatus);
        } else if (!animalStatus.isBlank()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(animalStatus);
        } else if (!utilityStatus.isBlank()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(utilityStatus);
        } else {
            companion.getBehaviorSettings().setLastWorkCycleSummary(this.farmingIntegratorTick.emitCode(tickSummary));
        }
    }

    public Map<String, Object> getFarmStats(long currentTick) {
        long resolvedTick = Math.max(0L, currentTick);
        if (this.cachedFarmStats.isEmpty() || resolvedTick - this.lastFarmStatsTick >= FARM_STATS_INTERVAL) {
            this.lastFarmStatsTick = resolvedTick;
            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("fields", this.farmingFieldManager.getManagedFields().size());
            stats.put("total_harvest", totalRecordedHarvest());
            stats.put("yield_by_crop", new LinkedHashMap<>(this.cumulativeYield));
            stats.put("plant_count", new LinkedHashMap<>(this.plantCount));
            stats.put("last_event", this.lastFarmEvent.isBlank() ? "farm:event:type=none" : this.lastFarmEvent);
            stats.put("updated_at", resolvedTick);
            this.cachedFarmStats = Map.copyOf(stats);
        }
        return this.cachedFarmStats;
    }

    public Map<String, String> getFarmContextForDialogue() {
        Map<String, String> context = new LinkedHashMap<>();
        context.put("event", this.lastFarmEvent.isBlank() ? "farm:event:type=none" : this.lastFarmEvent);
        context.put("emotion", this.lastFarmEmotion);
        context.put("fields", "farm:fields:count=" + this.farmingFieldManager.getManagedFields().size());
        context.put("harvest", "farm:harvest:total=" + totalRecordedHarvest());
        context.put("health", this.farmingFailureCount > 0 ? "farm:health:state=watch" : "farm:health:state=healthy");
        return context;
    }

    public void writeFarmNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtCompound farmNbt = new NbtCompound();
        farmNbt.putString("LastEvent", this.lastFarmEvent);
        farmNbt.putString("LastEmotion", this.lastFarmEmotion);
        NbtCompound yieldNbt = new NbtCompound();
        for (Map.Entry<String, Integer> entry : this.cumulativeYield.entrySet()) {
            yieldNbt.putInt(entry.getKey(), Math.max(0, entry.getValue()));
        }
        farmNbt.put("Yield", yieldNbt);
        NbtCompound plantNbt = new NbtCompound();
        for (Map.Entry<String, Integer> entry : this.plantCount.entrySet()) {
            plantNbt.putInt(entry.getKey(), Math.max(0, entry.getValue()));
        }
        farmNbt.put("PlantCount", plantNbt);
        NbtList plantedTicks = new NbtList();
        for (Map.Entry<String, Long> entry : this.plantedTickByCropType.entrySet()) {
            NbtCompound tickNbt = new NbtCompound();
            tickNbt.putString("Crop", entry.getKey());
            tickNbt.putLong("Tick", entry.getValue());
            plantedTicks.add(tickNbt);
        }
        farmNbt.put("PlantedTicks", plantedTicks);
        nbt.put(NBT_KEY_FARMING, farmNbt);
    }

    public void readFarmNbt(NbtCompound nbt) {
        this.lastFarmEvent = "";
        this.lastFarmEmotion = "farm:emotion=calm";
        this.cumulativeYield.clear();
        this.plantCount.clear();
        this.plantedTickByCropType.clear();
        if (nbt == null || !nbt.contains(NBT_KEY_FARMING)) {
            return;
        }
        NbtCompound farmNbt = nbt.getCompound(NBT_KEY_FARMING);
        this.lastFarmEvent = farmNbt.getString("LastEvent");
        this.lastFarmEmotion = farmNbt.getString("LastEmotion");
        NbtCompound yieldNbt = farmNbt.getCompound("Yield");
        for (String key : yieldNbt.getKeys()) {
            this.cumulativeYield.put(key, yieldNbt.getInt(key));
        }
        NbtCompound plantNbt = farmNbt.getCompound("PlantCount");
        for (String key : plantNbt.getKeys()) {
            this.plantCount.put(key, plantNbt.getInt(key));
        }
        NbtList plantedTicks = farmNbt.getList("PlantedTicks", NbtElement.COMPOUND_TYPE);
        for (NbtElement element : plantedTicks) {
            NbtCompound tickNbt = (NbtCompound) element;
            String crop = tickNbt.getString("Crop");
            if (!crop.isBlank()) {
                this.plantedTickByCropType.put(crop, tickNbt.getLong("Tick"));
            }
        }
    }

    int managedFieldCount() {
        return this.farmingFieldManager.getManagedFields().size();
    }

    int currentErrorCount() {
        return Math.max(0, this.farmingFailureCount);
    }

    double lastTickRuntimeMs() {
        return this.lastTickRuntimeMs;
    }

    int trackedCropFoodStock() {
        return totalTrackedFood(currentFoodInventory());
    }

    String emitIntegrationStatus() {
        FarmingFieldLayout.LayoutPlan layoutPlan = this.farmingFieldLayout.plan(Math.max(1, managedFieldCount() * 9));
        FarmingSeasonalPlanner.SeasonalPlan seasonalPlan = this.farmingSeasonalPlanner.plan(0L, preferredCropType(null), trackedCropFoodStock() < TARGET_STOCKPILE, trackedCropFoodStock() >= TRADE_CROP_RESERVE);
        return "farm:system:fields=" + managedFieldCount()
            + ":food=" + trackedCropFoodStock()
            + ":layout_water=" + layoutPlan.waterSources()
            + ":season=" + seasonalPlan.season();
    }

    private String firstNonBlank(String... statuses) {
        if (statuses == null) {
            return "";
        }
        for (String status : statuses) {
            if (status != null && !status.isBlank()) {
                return status;
            }
        }
        return "";
    }

    static String autoChainAction(String completedAction, boolean hasSeeds, boolean hasRipeCrops) {
        if ("harvest_ripe".equals(completedAction) && hasSeeds) {
            return "plant_crops";
        }
        if ("plant_crops".equals(completedAction) && hasRipeCrops) {
            return "harvest_ripe";
        }
        return "";
    }

    static String farmChainStatusCode(String fromAction, String toAction) {
        return "farm:chain:" + fromAction + "_to_" + toAction;
    }

    static long predictTicksToMature(String cropType, int currentAge, int maxAge, Map<String, Deque<Long>> growthHistory, long fallbackTicksPerStage) {
        int remaining = Math.max(0, maxAge - currentAge);
        if (remaining == 0) {
            return 0L;
        }
        Deque<Long> history = growthHistory == null ? null : growthHistory.get(normalizeCropType(cropType));
        long observedAverage = computeAverageGrowthDuration(history);
        if (observedAverage > 0L) {
            return Math.round((double) observedAverage * remaining / Math.max(1, maxAge));
        }
        return remaining * Math.max(0L, fallbackTicksPerStage);
    }

    static boolean isWorthWaiting(long predictedTicks, long maxWaitTicks) {
        return predictedTicks <= maxWaitTicks;
    }

    static String seedShortageStatusCode(String cropType, int missingCount) {
        return "farm:seed_shortage:" + normalizeCropType(cropType) + ":" + Math.max(0, missingCount);
    }

    static int computeSeedShortage(int emptyFarmlandCount, int seedCount) {
        return Math.max(0, emptyFarmlandCount - seedCount);
    }

    static boolean hasSeedShortage(int emptyFarmlandCount, int seedCount) {
        return computeSeedShortage(emptyFarmlandCount, seedCount) > 0;
    }

    void recordYield(String cropType, int count, MemorySystem memory) {
        String normalized = normalizeCropType(cropType);
        this.cumulativeYield.merge(normalized, Math.max(0, count), Integer::sum);
        if (memory != null) {
            memory.recordActionOutcome(yieldOutcomeKey(normalized), true, 0L, null, String.valueOf(Math.max(0, count)));
        }
    }

    static String yieldOutcomeKey(String cropType) {
        return "farm_yield_" + normalizeCropType(cropType);
    }

    static int addYield(int currentTotal, int harvested) {
        return Math.max(0, currentTotal) + Math.max(0, harvested);
    }

    static String diversifyStatusCode(String suggestedCrop) {
        return "farm:diversify:" + normalizeCropType(suggestedCrop);
    }

    static boolean needsDiversification(Deque<String> harvestHistory, int consecutiveThreshold) {
        if (harvestHistory == null || harvestHistory.size() < consecutiveThreshold || consecutiveThreshold <= 1) {
            return false;
        }
        String baseline = normalizeCropType(harvestHistory.peekFirst());
        int streak = 0;
        for (String crop : harvestHistory) {
            if (!normalizeCropType(crop).equals(baseline)) {
                return false;
            }
            streak++;
        }
        return streak >= consecutiveThreshold;
    }

    static String pickDiverseCrop(Deque<String> harvestHistory, List<String> allCrops) {
        String current = harvestHistory == null || harvestHistory.isEmpty() ? "" : normalizeCropType(harvestHistory.peekFirst());
        for (String crop : allCrops) {
            if (!normalizeCropType(crop).equals(current)) {
                return normalizeCropType(crop);
            }
        }
        return current;
    }

    static BlockPos[] computeFarmBounds(Set<BlockPos> farmlandPositions) {
        if (farmlandPositions == null || farmlandPositions.isEmpty()) {
            return new BlockPos[] {BlockPos.ORIGIN, BlockPos.ORIGIN};
        }
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (BlockPos pos : farmlandPositions) {
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX());
            maxY = Math.max(maxY, pos.getY());
            maxZ = Math.max(maxZ, pos.getZ());
        }
        return new BlockPos[] {new BlockPos(minX, minY, minZ), new BlockPos(maxX, maxY, maxZ)};
    }

    FieldBounds detectFieldBounds(BlockPos start, ServerWorld world) {
        if (start == null || world == null) {
            return new FieldBounds(BlockPos.ORIGIN, BlockPos.ORIGIN, 0);
        }
        Set<BlockPos> farmland = collectFarmlandCluster(start, world, FIELD_SCAN_MAX_RADIUS);
        if (farmland.isEmpty()) {
            return new FieldBounds(start.toImmutable(), start.toImmutable(), 0);
        }
        BlockPos[] bounds = computeFarmBounds(farmland);
        return new FieldBounds(bounds[0], bounds[1], farmland.size());
    }

    static Set<BlockPos> collectFarmlandCluster(BlockPos start, WorldView world, int maxRadius) {
        if (start == null || world == null || !world.getBlockState(start).isOf(Blocks.FARMLAND)) {
            return Set.of();
        }
        Set<BlockPos> visited = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start.toImmutable());
        while (!queue.isEmpty()) {
            BlockPos current = queue.removeFirst();
            if (!visited.add(current)) {
                continue;
            }
            for (BlockPos next : List.of(current.north(), current.south(), current.east(), current.west())) {
                if (visited.contains(next) || !next.isWithinDistance(start, maxRadius) || !world.getBlockState(next).isOf(Blocks.FARMLAND)) {
                    continue;
                }
                queue.addLast(next.toImmutable());
            }
        }
        return visited;
    }

    List<BlockPos> detectBoundary(FieldBounds field, ServerWorld world) {
        if (field == null || world == null || field.area() <= 0) {
            return List.of();
        }
        Set<BlockPos> farmland = new HashSet<>();
        for (BlockPos pos : BlockPos.iterate(field.min(), field.max())) {
            if (world.getBlockState(pos).isOf(Blocks.FARMLAND)) {
                farmland.add(pos.toImmutable());
            }
        }
        return detectBoundary(farmland);
    }

    static List<BlockPos> detectBoundary(Set<BlockPos> farmland) {
        if (farmland == null || farmland.isEmpty()) {
            return List.of();
        }
        return farmland.stream()
            .filter(pos -> isBorderFarmland(pos, farmland))
            .sorted(Comparator.comparingInt(BlockPos::getX).thenComparingInt(BlockPos::getZ))
            .toList();
    }

    static boolean isBorderFarmland(BlockPos pos, Set<BlockPos> allFarmland) {
        if (pos == null || allFarmland == null || !allFarmland.contains(pos)) {
            return false;
        }
        return List.of(pos.north(), pos.south(), pos.east(), pos.west()).stream().anyMatch(neighbor -> !allFarmland.contains(neighbor));
    }

    static String farmBoundsStatusCode(BlockPos min, BlockPos max) {
        return "farm:bounds:" + min.getX() + "," + min.getZ() + ":" + max.getX() + "," + max.getZ();
    }

    static BlockPos selectNearestMatureCrop(List<BlockPos> maturePositions, BlockPos companionPos) {
        if (maturePositions == null || maturePositions.isEmpty() || companionPos == null) {
            return null;
        }
        return sortByDistance(maturePositions, companionPos).getFirst();
    }

    static List<BlockPos> sortByDistance(List<BlockPos> positions, BlockPos origin) {
        if (positions == null) {
            return List.of();
        }
        return positions.stream().sorted(Comparator.comparingDouble(pos -> pos.getSquaredDistance(origin))).toList();
    }

    static boolean isAnomalousBlockOnFarmland(String blockId) {
        if (blockId == null || blockId.isBlank()) {
            return false;
        }
        String normalized = blockId.toLowerCase(Locale.ROOT);
        return normalized.contains("grass") || normalized.contains("flower") || normalized.contains("dandelion") || normalized.contains("fern");
    }

    static String farmAnomalyStatusCode(String blockType, int count) {
        return "farm:anomaly:" + normalizeCropType(blockType) + ":" + Math.max(0, count);
    }

    static int countAnomalousBlocks(Map<BlockPos, String> blockStates) {
        if (blockStates == null || blockStates.isEmpty()) {
            return 0;
        }
        return (int) blockStates.values().stream().filter(FarmingTaskController::isAnomalousBlockOnFarmland).count();
    }

    static String emeraldCycleStatusCode(int wheatCount) {
        return "farm:emerald_cycle:ready:" + Math.max(0, wheatCount);
    }

    static boolean shouldStartEmeraldCycle(int wheatCount, int threshold, boolean tradeAvailable) {
        return tradeAvailable && wheatCount >= threshold;
    }

    static String emeraldCyclePhase(boolean farming, boolean trading) {
        if (trading) {
            return "trading";
        }
        if (farming) {
            return "farming";
        }
        return "idle";
    }

    static boolean shouldSuspendForNight(boolean isNight, String currentAction) {
        return isNight && !blankToEmpty(currentAction).isBlank();
    }

    private boolean shouldPauseForNight(CompanionEntity companion, String currentAction) {
        if (!shouldSuspendForNight(isNightTime(companion.getWorld().getTime()), currentAction)) {
            return false;
        }
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return true;
        }
        BlockPos anchor = rememberedFarmAnchor(companion, companion.getBlockPos());
        if (anchor == null) {
            return true;
        }
        FieldBounds fieldBounds = detectFieldBounds(anchor, serverWorld);
        return !this.farmingNightPolicy.canFarmAtNight(fieldBounds, serverWorld);
    }

    void suspendFarming(CompanionEntity companion) {
        if (companion == null || companion.getBehaviorSettings().getRequestedFarmingAction().isBlank()) {
            return;
        }
        this.suspendedAction = companion.getBehaviorSettings().getRequestedFarmingAction();
        this.suspendedTarget = companion.getBehaviorSettings().getRequestedFarmingTarget();
        companion.getBehaviorSettings().setRequestedFarmingAction("");
        companion.getBehaviorSettings().setRequestedFarmingTarget("");
        companion.getBehaviorSettings().setLastWorkCycleSummary(nightSuspendStatusCode());
    }

    void resumeFarming(CompanionEntity companion) {
        if (companion == null || this.suspendedAction.isBlank()) {
            return;
        }
        companion.getBehaviorSettings().setRequestedFarmingAction(this.suspendedAction);
        companion.getBehaviorSettings().setRequestedFarmingTarget(this.suspendedTarget);
        this.suspendedAction = "";
        this.suspendedTarget = "";
    }

    static String nightSuspendStatusCode() {
        return "farm:suspended:night";
    }

    static int computeEfficiency(int yieldCount, int plantedCount) {
        if (yieldCount <= 0 || plantedCount <= 0) {
            return 0;
        }
        return (int) Math.max(0L, Math.round((yieldCount * 100.0D) / plantedCount));
    }

    static String efficiencyStatusCode(Map<String, Integer> yields, Map<String, Integer> planted) {
        if (yields == null || yields.isEmpty()) {
            return "farm:efficiency";
        }
        return "farm:efficiency:" + yields.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(entry -> entry.getKey() + "=" + computeEfficiency(entry.getValue(), planted == null ? 0 : planted.getOrDefault(entry.getKey(), 0)))
            .reduce((left, right) -> left + ":" + right)
            .orElse("");
    }

    void recordPlantEvent(String cropType) {
        this.plantCount.merge(normalizeCropType(cropType), 1, Integer::sum);
    }

    static long estimateTicksToMature(int currentAge, int maxAge, long ticksPerGrowthStage) {
        int remaining = Math.max(0, maxAge - currentAge);
        return remaining * ticksPerGrowthStage;
    }

    static String formatMaturityEstimate(long ticks) {
        return "maturity:in_ticks:" + ticks;
    }

    static boolean shouldSuggestCropRotationForTest(Deque<String> recentCrops, int threshold) {
        if (recentCrops == null || recentCrops.isEmpty()) {
            return false;
        }
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String crop : recentCrops) {
            counts.merge(crop, 1, Integer::sum);
        }
        return counts.values().stream().anyMatch(count -> count >= threshold);
    }

    static String idleAutonomySuggestion(boolean hasCrops, boolean hasContainer, int freeSlots, boolean nightTime) {
        if (hasCrops) {
            return "farm:idle:harvest_ready";
        }
        if (freeSlots <= 2 && hasContainer) {
            return "farm:idle:store";
        }
        if (nightTime) {
            return "farm:idle:sleep";
        }
        return "";
    }

    static boolean isIdleSuggestCoolingDown(int cooldownTicks) {
        return cooldownTicks > 0;
    }

    static int nextIdleSuggestCooldown(int currentCooldown, boolean justSuggested) {
        if (justSuggested) {
            return 60;
        }
        return Math.max(0, currentCooldown - 1);
    }

    static boolean canSleepAtTime(long timeOfDay) {
        long normalized = Math.floorMod(timeOfDay, 24000L);
        return normalized >= 12542L;
    }

    static String sleepStatusMessage(boolean canSleep, boolean bedNearby) {
        if (!canSleep) {
            return "sleep:not_night";
        }
        if (!bedNearby) {
            return "sleep:no_bed";
        }
        return "sleep:ready";
    }

    static String nextActionAfterSuccess(String currentAction, boolean hasCrops, boolean nightTime) {
        if (currentAction == null) {
            return "";
        }
        if (currentAction.equals("prepare_farmland")) {
            return hasCrops ? "plant_crops" : "";
        }
        if (currentAction.equals("plant_crops")) {
            return hasCrops && nightTime ? "harvest_ripe" : "";
        }
        return "";
    }

    static boolean needsMoreCropForTradeForTest(String cropType, int currentCount, int needed) {
        return currentCount < needed;
    }

    static int farmSizeWidth(int farmlandCount) {
        int width = (int) Math.ceil(Math.sqrt(Math.max(1, farmlandCount)));
        return width % 2 == 0 ? width + 1 : width;
    }

    static int farmExpansionTargetSize(int currentSize, boolean needsExpansion) {
        if (!needsExpansion) {
            return currentSize;
        }
        return Math.min(AutoFieldExpander.MAX_FIELD_SIZE, Math.max(3, currentSize + 2));
    }

    static boolean needsFarmExpansion(int expansionBlocks, int farmlandCount) {
        return farmlandCount < 25 && expansionBlocks > 0;
    }

    static String farmExpansionStatusCode(int expansionBlocks) {
        return "farming:expand:blocks=" + Math.max(0, expansionBlocks);
    }

    static String farmRotationStatusCode(String crop) {
        return "farming:rotation:next=" + normalizeCropType(crop);
    }

    static String cropSelectionStatusCode(String crop) {
        return "farming:selection:crop=" + normalizeCropType(crop);
    }

    Map<String, Integer> currentFoodInventory() {
        Map<String, Integer> foodInventory = new LinkedHashMap<>();
        for (String item : TRACKED_FOOD_ITEMS) {
            int count = this.inventoryController.countMatchingTarget(item);
            if (count > 0) {
                foodInventory.put(item, count);
            }
        }
        return foodInventory;
    }

    static int totalTrackedFood(Map<String, Integer> foodInventory) {
        if (foodInventory == null || foodInventory.isEmpty()) {
            return 0;
        }
        return foodInventory.values().stream().mapToInt(Integer::intValue).sum();
    }

    static double predictDaysRemaining(int currentFood, double dailyConsumption) {
        if (dailyConsumption <= 0.0D) {
            return Double.POSITIVE_INFINITY;
        }
        return Math.max(0.0D, currentFood / dailyConsumption);
    }

    static String foodSupplyStatusCode(int currentFood, double dailyConsumption) {
        double daysRemaining = predictDaysRemaining(currentFood, dailyConsumption);
        if (!Double.isFinite(daysRemaining) || daysRemaining > LOW_FOOD_THRESHOLD_DAYS) {
            return "";
        }
        return "food:supply_low:days=" + Math.max(0, (int) Math.floor(daysRemaining));
    }

    static boolean shouldAutoStartFarming(int currentFood, double dailyConsumption, boolean farmingInProgress) {
        if (farmingInProgress) {
            return false;
        }
        return predictDaysRemaining(currentFood, dailyConsumption) <= FARM_TRIGGER_DAYS;
    }

    static String autoFarmStatusCode() {
        return "farming:auto_start:reason=low_food";
    }

    static double analyzeFoodDiversity(Map<String, Integer> foodInventory) {
        if (foodInventory == null || foodInventory.isEmpty()) {
            return 0.0D;
        }
        long distinctFoods = foodInventory.entrySet().stream()
            .filter(entry -> entry.getValue() != null && entry.getValue() > 0)
            .map(Map.Entry::getKey)
            .distinct()
            .count();
        return Math.min(1.0D, distinctFoods / (double) MIN_FOOD_TYPES);
    }

    static String mostNeededFood(Map<String, Integer> foodInventory) {
        Map<String, Integer> inventory = foodInventory == null ? Map.of() : foodInventory;
        return TRACKED_FOOD_ITEMS.stream()
            .min(Comparator.comparingInt(item -> inventory.getOrDefault(item, 0)))
            .orElse("");
    }

    static String foodDiversityStatusCode(String item) {
        return "food:diversity:needed=" + normalizeCropType(item);
    }

    static boolean isEmergencyFoodState(int currentFood) {
        return currentFood <= EMERGENCY_FOOD_THRESHOLD;
    }

    static String determineEmergencyFoodAction(boolean cropsNearby, boolean animalsNearby) {
        if (cropsNearby) {
            return "food:emergency:action=harvest";
        }
        if (animalsNearby) {
            return "food:emergency:action=hunt";
        }
        return "food:emergency:action=explore";
    }

    static boolean needsFoodRestocking(int currentFood) {
        return currentFood < MIN_STOCKPILE;
    }

    static int foodRestockAmount(int currentFood) {
        return Math.max(0, TARGET_STOCKPILE - currentFood);
    }

    static String foodRestockStatusCode(int amount) {
        return "food:restock_needed:amount=" + Math.max(0, amount);
    }

    static String foodPlanningStatus(
        Map<String, Integer> foodInventory,
        double dailyConsumption,
        boolean cropsNearby,
        boolean animalsNearby,
        boolean farmingInProgress
    ) {
        int currentFood = totalTrackedFood(foodInventory);
        if (isEmergencyFoodState(currentFood)) {
            return determineEmergencyFoodAction(cropsNearby, animalsNearby);
        }
        String lowSupply = foodSupplyStatusCode(currentFood, dailyConsumption);
        if (!lowSupply.isBlank()) {
            return lowSupply;
        }
        if (shouldAutoStartFarming(currentFood, dailyConsumption, farmingInProgress)) {
            return autoFarmStatusCode();
        }
        if (needsFoodRestocking(currentFood)) {
            return foodRestockStatusCode(foodRestockAmount(currentFood));
        }
        if (analyzeFoodDiversity(foodInventory) < 1.0D) {
            return foodDiversityStatusCode(mostNeededFood(foodInventory));
        }
        return "";
    }

    static boolean shouldSwitchStrategyAfterFailures(int failures) {
        return failures >= 3;
    }

    private void rememberFarmPoi(CompanionEntity companion, BlockPos pos) {
        companion.getMemorySystem().rememberPointOfInterest("farm", classifyFarmSize(countNearbyFarmland(companion, pos)), pos, companion.getWorld().getTime());
    }

    private void registerManagedField(CompanionEntity companion, BlockPos farmlandPos, String cropType) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }
        this.farmingFieldManager.registerField(detectFieldBounds(farmlandPos, serverWorld), cropType);
    }

    private String currentFieldCreationStatus(CompanionEntity companion, BlockPos anchor, String cropType) {
        FarmingFieldCreator.FieldPlan fieldPlan = planFieldCreation(companion, anchor, cropType);
        return this.farmingFieldCreator.emitCode(fieldPlan.width(), fieldPlan.depth(), fieldPlan.cropType());
    }

    private FarmingFieldCreator.FieldPlan planFieldCreation(CompanionEntity companion, BlockPos anchor, String cropType) {
        String resolvedCropType = cropType == null || cropType.isBlank() ? preferredCropType(companion) : cropType;
        if (!(companion.getWorld() instanceof ServerWorld serverWorld) || anchor == null) {
            return this.farmingFieldCreator.planDefaultField(resolvedCropType);
        }
        FieldBounds fieldBounds = detectFieldBounds(anchor, serverWorld);
        int width = Math.max(1, fieldBounds.max().getX() - fieldBounds.min().getX() + 1);
        int depth = Math.max(1, fieldBounds.max().getZ() - fieldBounds.min().getZ() + 1);
        if (fieldBounds.area() <= 1) {
            return this.farmingFieldCreator.planDefaultField(resolvedCropType);
        }
        return this.farmingFieldCreator.planField(width, depth, resolvedCropType);
    }

    private String currentHarvestCalendarStatus(CompanionEntity companion, String cropType, long currentTick) {
        String normalizedCropType = normalizeCropType(cropType);
        Long plantedTick = this.plantedTickByCropType.get(normalizedCropType);
        if (plantedTick == null) {
            plantedTick = this.plantedTickByCropType.values().stream().max(Long::compareTo).orElse(null);
        }
        if (plantedTick == null) {
            return "";
        }
        if (companion == null || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            long predictedTick = this.harvestCalendar.predictHarvest(normalizedCropType, plantedTick, 1.0D);
            if (predictedTick <= currentTick) {
                return "";
            }
            return this.farmingHarvestCalendar.emitCode(
                normalizedCropType,
                this.farmingHarvestCalendar.plan(normalizedCropType, plantedTick, predictedTick, true, hasBoneMeal(this.inventoryController))
            );
        }
        FieldBounds fieldBounds = this.farmingFieldManager.getManagedFields().stream()
            .filter(field -> normalizeCropType(field.cropType()).equals(normalizedCropType))
            .findFirst()
            .map(FarmingFieldManager.ManagedField::bounds)
            .orElseGet(() -> detectFieldBounds(companion.getBlockPos(), serverWorld));
        BlockPos soilPos = fieldBounds.min();
        FarmingSoilQualityAnalyzer.SoilQualityReport soilReport = this.farmingSoilQualityAnalyzer.analyze(serverWorld, soilPos, normalizedCropType);
        boolean irrigated = inspectIrrigation(companion, fieldBounds).dryBlocks() == 0;
        boolean accelerated = hasBoneMeal(this.inventoryController);
        long predictedTick = this.farmingGrowthPredictor.predictHarvestTime(
            normalizedCropType,
            plantedTick,
            Math.max(0, serverWorld.getLightLevel(soilPos.up())),
            irrigated || soilReport.hydrated(),
            soilReport.growthModifier()
        );
        if (predictedTick <= currentTick) {
            return "";
        }
        return this.farmingHarvestCalendar.emitCode(
            normalizedCropType,
            this.farmingHarvestCalendar.plan(normalizedCropType, plantedTick, predictedTick, irrigated, accelerated)
        );
    }

    private int countNearbyFarmland(CompanionEntity companion, BlockPos center) {
        Set<BlockPos> farmland = new HashSet<>();
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 1, 4))) {
            if (companion.getWorld().getBlockState(pos).isOf(Blocks.FARMLAND)) {
                farmland.add(pos.toImmutable());
            }
        }
        return farmland.size();
    }

    private int countEmptyFarmlandNear(CompanionEntity companion, BlockPos center) {
        int count = 0;
        for (BlockPos pos : BlockPos.iterate(center.add(-3, -1, -3), center.add(3, 1, 3))) {
            if (companion.getWorld().getBlockState(pos).isOf(Blocks.FARMLAND) && companion.getWorld().getBlockState(pos.up()).isAir()) {
                count++;
            }
        }
        return count;
    }

    private boolean hasSeedsForCrop(String cropType) {
        return this.inventoryController.countMatchingTarget(cropType) > 0 || this.inventoryController.countMatchingTarget(cropType + "_seed") > 0;
    }

    private FarmEmergencyHandler.EmergencyLevel detectFarmEmergencyLevel(CompanionEntity companion) {
        int nearbyHostiles = companion.getWorld().getEntitiesByClass(
            net.minecraft.entity.mob.HostileEntity.class,
            companion.getBoundingBox().expand(8.0D),
            entity -> entity.isAlive()
        ).size();
        if (nearbyHostiles > 0) {
            return this.farmEmergencyHandler.detectEmergency(FarmEmergencyHandler.MOB_TRAMPLING);
        }
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 1, 4))) {
            if (companion.getWorld().getBlockState(pos).isOf(Blocks.WATER)) {
                return this.farmEmergencyHandler.detectEmergency(FarmEmergencyHandler.WATER_OVERFLOW);
            }
        }
        return FarmEmergencyHandler.EmergencyLevel.NONE;
    }

    private int totalRecordedHarvest() {
        return this.cumulativeYield.values().stream().mapToInt(Integer::intValue).sum();
    }

    private String currentFoodSecurityStatus() {
        Map<String, Integer> inventory = currentFoodInventory();
        int reserve = totalTrackedFood(inventory);
        if (this.emergencyFoodReserve.isLow(reserve)) {
            return this.emergencyFoodReserve.emitCode(this.emergencyFoodReserve.getDeficit(reserve));
        }
        long forecast = this.foodConsumptionPredictor.predict(reserve, DEFAULT_DAILY_CONSUMPTION / 24000.0D);
        int diversity = this.foodDiversityManager.countFoodTypes(new ArrayList<>(inventory.keySet()));
        FoodSecurityReporter.SecurityLevel level = this.foodSecurityReporter.assess(reserve, diversity, forecast);
        if (level == FoodSecurityReporter.SecurityLevel.SAFE) {
            return "";
        }
        return this.foodSecurityReporter.emitCode(level, reserve, diversity);
    }

    private String currentCookingStatus() {
        List<AutoCookingController.CookingRecipe> recipes = this.autoCookingController.planCooking(cookingInventorySnapshot());
        if (recipes.isEmpty()) {
            return "";
        }
        return this.autoCookingController.emitCode(recipes.getFirst());
    }

    private String currentSupplyChainStatus(CompanionEntity companion, BlockPos center) {
        FoodSupplyChain.SupplyChainReport report = this.foodSupplyChain.getChainStatus(
            countSeedStock(),
            countNearbyFarmland(companion, center),
            countRawFoodStock(),
            countCookedFoodStock()
        );
        return "none".equals(this.foodSupplyChain.identifyBottleneck(report)) ? "" : this.foodSupplyChain.emitCode(report);
    }

    private String currentProtectionStatus(CompanionEntity companion, BlockPos center, int farmlandCount) {
        FieldBounds fieldBounds = companion.getWorld() instanceof ServerWorld serverWorld
            ? detectFieldBounds(center, serverWorld)
            : new FieldBounds(center, center, farmlandCount);
        if (companion.getWorld() instanceof ServerWorld serverWorld) {
            String cropRiskStatus = currentCropRiskStatus(serverWorld, fieldBounds);
            if (!cropRiskStatus.isBlank()) {
                return cropRiskStatus;
            }
            String lightingStatus = currentLightingStatus(serverWorld, fieldBounds);
            if (!lightingStatus.isBlank()) {
                return lightingStatus;
            }
        }
        String irrigationStatus = currentIrrigationStatus(companion, fieldBounds);
        if (!irrigationStatus.isBlank()) {
            return irrigationStatus;
        }
        String fenceStatus = currentFenceStatus(companion, fieldBounds);
        if (!fenceStatus.isBlank()) {
            return fenceStatus;
        }
        List<String> plan = this.cropProtectionManager.planProtection(farmSizeWidth(farmlandCount), farmSizeWidth(farmlandCount));
        return plan.isEmpty() ? "" : this.cropProtectionManager.emitCode(plan);
    }

    private String currentSoilStatus(CompanionEntity companion, BlockPos farmlandPos, String cropType) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld) || farmlandPos == null) {
            return "";
        }
        FarmingSoilQualityAnalyzer.SoilQualityReport report = this.farmingSoilQualityAnalyzer.analyze(serverWorld, farmlandPos, cropType);
        if (report.score() >= FarmingSoilQualityAnalyzer.STABLE_THRESHOLD) {
            return "";
        }
        return this.farmingSoilQualityAnalyzer.emitCode(cropType, report);
    }

    private String currentRotationPlanningStatus(CompanionEntity companion, FieldBounds fieldBounds, String cropType, BlockPos farmlandPos, long currentTick) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld) || fieldBounds == null || farmlandPos == null) {
            return "";
        }
        FarmingSoilQualityAnalyzer.SoilQualityReport soilReport = this.farmingSoilQualityAnalyzer.analyze(serverWorld, farmlandPos, cropType);
        FarmingCropRotation.RotationPlan plan = this.farmingCropRotation.plan(
            fieldRotationId(fieldBounds),
            cropType,
            soilReport,
            projectedHarvestTicks(serverWorld, farmlandPos, currentTick, soilReport),
            currentTick
        );
        return normalizeCropType(plan.cropType()).equals(normalizeCropType(cropType)) ? "" : this.farmingCropRotation.emitCode(plan);
    }

    private String currentGrowthForecastStatus(CompanionEntity companion, BlockPos cropPos, String cropType, long currentTick) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld) || cropPos == null) {
            return "";
        }
        BlockState state = serverWorld.getBlockState(cropPos);
        if (!(state.getBlock() instanceof CropBlock crop)) {
            return "";
        }
        BlockPos farmlandPos = cropPos.down();
        FarmingSoilQualityAnalyzer.SoilQualityReport soilReport = this.farmingSoilQualityAnalyzer.analyze(serverWorld, farmlandPos, cropType);
        Long plantedTick = this.plantedTickByCropType.get(normalizeCropType(cropType));
        FarmingGrowthPredictor.GrowthForecast forecast = this.farmingGrowthPredictor.forecast(
            cropType,
            plantedTick == null ? currentTick : plantedTick,
            currentTick,
            crop.getAge(state),
            crop.getMaxAge(),
            Math.max(0, serverWorld.getLightLevel(cropPos)),
            soilReport.hydrated(),
            soilReport.growthModifier()
        );
        return forecast.remainingTicks() <= 0L ? "" : this.farmingGrowthPredictor.emitForecast(cropType, forecast);
    }

    private Map<String, Long> projectedHarvestTicks(
        ServerWorld serverWorld,
        BlockPos farmlandPos,
        long currentTick,
        FarmingSoilQualityAnalyzer.SoilQualityReport soilReport
    ) {
        Map<String, Long> projectedTicks = new LinkedHashMap<>();
        int lightLevel = Math.max(0, serverWorld.getLightLevel(farmlandPos.up()));
        for (String candidateCrop : CROP_ROTATION_ORDER) {
            projectedTicks.put(
                candidateCrop,
                currentTick + this.farmingGrowthPredictor.predictRemainingTicks(
                    candidateCrop,
                    0,
                    maxAgeForCrop(candidateCrop),
                    lightLevel,
                    soilReport != null && soilReport.hydrated(),
                    soilReport == null ? 1.0D : soilReport.growthModifier()
                )
            );
        }
        return Map.copyOf(projectedTicks);
    }

    private int maxAgeForCrop(String cropType) {
        return "beetroot".equals(normalizeCropType(cropType)) ? 3 : 7;
    }

    private String fieldRotationId(FieldBounds fieldBounds) {
        if (fieldBounds == null) {
            return "field:unknown";
        }
        return "field:" + formatPos(fieldBounds.min()) + ":" + formatPos(fieldBounds.max());
    }

    private String currentSeasonStatus(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return "";
        }
        String weather = serverWorld.isRaining() ? "rain" : "clear";
        String biome = serverWorld.getBiome(companion.getBlockPos()).getIdAsString();
        String recommendedCrop = this.farmingSeasonAdvisor.recommendCrop(biome, weather);
        String currentTarget = blankToEmpty(companion.getBehaviorSettings().getRequestedFarmingTarget());
        return normalizeCropType(recommendedCrop).equals(normalizeCropType(currentTarget))
            ? ""
            : this.farmingSeasonAdvisor.emitCode(recommendedCrop, weather);
    }

    private String currentLayoutStatus(BlockPos farmlandPos, int farmlandCount) {
        if (farmlandPos == null || farmlandCount <= 0) {
            return "";
        }
        return this.farmingFieldLayout.emitCode(this.farmingFieldLayout.plan(farmlandCount));
    }

    private String currentPlantingPatternStatus(BlockPos farmlandPos, int farmlandCount, String cropType) {
        if (farmlandPos == null || farmlandCount <= 0) {
            return "";
        }
        int width = farmSizeWidth(farmlandCount);
        int depth = Math.max(1, (int) Math.ceil((double) farmlandCount / Math.max(1, width)));
        FarmingPlantingPattern pattern = this.farmingPlantingPattern;
        return pattern.emitCode(cropType, pattern.getPattern(cropType, new FieldBounds(farmlandPos, farmlandPos.add(width - 1, 0, depth - 1), farmlandCount)).size());
    }

    private String currentSeedSelectionStatus(CompanionEntity companion, BlockPos farmlandPos, String cropType) {
        if (companion == null || farmlandPos == null) {
            return "";
        }
        BlockState farmland = companion.getWorld().getBlockState(farmlandPos);
        int moisture = farmland.contains(Properties.MOISTURE) ? farmland.get(Properties.MOISTURE) : 0;
        int lightLevel = Math.max(0, companion.getWorld().getLightLevel(farmlandPos.up()));
        FarmingSeedSelector.SeedPlan plan = this.farmingSeedSelector.select(
            cropInventorySnapshot(),
            currentFoodInventory(),
            cropType,
            lightLevel,
            moisture,
            moisture > 0
        );
        return this.farmingSeedSelector.emitCode(plan);
    }

    private String currentDamageStatus(CompanionEntity companion, BlockPos farmlandPos) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld) || farmlandPos == null) {
            return "";
        }
        return currentDamageStatus(serverWorld, detectFieldBounds(farmlandPos, serverWorld));
    }

    private String currentDamageStatus(ServerWorld serverWorld, FieldBounds fieldBounds) {
        FarmingDamageDetector.DamageReport report = this.farmingDamageDetector.inspect(fieldBounds, serverWorld);
        if (report.affectedBlocks() <= 0 || FarmingDamageDetector.TYPE_NONE.equals(report.type())) {
            return "";
        }
        return this.farmingDamageDetector.emitCode(report);
    }

    private String currentRepairStatus(CompanionEntity companion, BlockPos farmlandPos, String cropType) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld) || farmlandPos == null) {
            return "";
        }
        return currentRepairStatus(serverWorld, detectFieldBounds(farmlandPos, serverWorld), cropType);
    }

    private String currentRepairStatus(ServerWorld serverWorld, FieldBounds fieldBounds, String cropType) {
        FarmingDamageDetector.DamageReport report = this.farmingDamageDetector.inspect(fieldBounds, serverWorld);
        if (report.affectedBlocks() <= 0 || FarmingDamageDetector.TYPE_NONE.equals(report.type())) {
            return "";
        }
        return this.farmingFieldRepair.emitCode(this.farmingFieldRepair.plan(report, cropType));
    }

    private String currentSeedTradeStatus(String cropType, int emptyFarmlandCount, Map<String, Integer> inventory) {
        String seedKey = this.autoReplantController.getSeedForCrop(cropType);
        int currentSeedCount = inventory.getOrDefault(seedKey, 0);
        int shortage = computeSeedShortage(emptyFarmlandCount, currentSeedCount);
        FarmingSeedTradeStrategy.SeedTradePlan plan = this.farmingSeedTradeStrategy.plan(cropType, shortage, inventory);
        return this.farmingSeedTradeStrategy.emitCode(plan);
    }

    private String currentCropRiskStatus(ServerWorld serverWorld, FieldBounds fieldBounds) {
        String risk = this.farmingCropRiskDetector.detectRisk(fieldBounds, serverWorld);
        return FarmingCropRiskDetector.RISK_NONE.equals(risk) ? "" : this.farmingCropRiskDetector.emitCode(risk, fieldBounds);
    }

    private String currentLightingStatus(ServerWorld serverWorld, FieldBounds fieldBounds) {
        FarmingLightManager.LightingReport report = this.farmingLightManager.inspect(fieldBounds, serverWorld);
        return report.darkSpots() <= 0 ? "" : this.farmingLightManager.emitCode(report);
    }

    private String currentWaterFlowStatus(int farmlandCount) {
        if (farmlandCount <= 0) {
            return "";
        }
        int width = farmSizeWidth(farmlandCount);
        int depth = Math.max(1, (int) Math.ceil((double) farmlandCount / Math.max(1, width)));
        FarmingLayoutOptimizer.FieldLayout layout = this.farmingLayoutOptimizer.calculateOptimalLayout(width, depth);
        return this.farmingWaterFlowAnalyzer.emitCode(this.farmingWaterFlowAnalyzer.analyze(farmlandCount, layout.waterSpots().size()));
    }

    private String currentPlantingSpecialistStatus(String cropType, int seedCount, int emptyFarmlandCount) {
        String normalized = normalizeCropType(cropType);
        if ("beetroot".equals(normalized)) {
            return "farm:beetroot:seed_pressure=" + Math.max(0, Math.max(0, emptyFarmlandCount - seedCount));
        }
        if ("carrot".equals(normalized) && this.carrotFarmingSpecialist.needsReserve(seedCount)) {
            return this.carrotFarmingSpecialist.emitCode(seedCount);
        }
        return "";
    }

    private String currentHarvestSpecialistStatus(String cropType, List<ItemStack> drops, FieldBounds fieldBounds, ServerWorld serverWorld) {
        String normalized = normalizeCropType(cropType);
        if ("wheat".equals(normalized)) {
            int wheatCount = this.inventoryController.countMatchingTarget("wheat");
            int seedReserve = this.inventoryController.countMatchingTarget("wheat_seeds");
            int emeraldsPerStack = this.farmingEmeraldCycle.emeraldsPerStack("wheat");
            return "farm:wheat:seed_cycle:reserve=" + Math.max(0, seedReserve)
                + ":emeralds=" + Math.max(0, (wheatCount / 64) * Math.max(0, emeraldsPerStack));
        }
        if ("potato".equals(normalized)) {
            int poisonousCount = this.potatoFarmingSpecialist.countPoisonousPotatoes(drops);
            return poisonousCount > 0 ? this.potatoFarmingSpecialist.emitCode(poisonousCount) : "";
        }
        if ("carrot".equals(normalized)) {
            return this.carrotFarmingSpecialist.emitCode(this.inventoryController.countMatchingTarget("carrot"));
        }
        if ("melon".equals(normalized)) {
            return "farm:melon:harvest:stems=" + Math.max(0, countNearbyMelonStems(fieldBounds, serverWorld)) + ":melons=" + Math.max(0, countHarvestedMelons(drops));
        }
        if ("pumpkin".equals(normalized)) {
            return "farm:pumpkin:harvest:stems=" + Math.max(0, countNearbyPumpkinStems(fieldBounds, serverWorld)) + ":pumpkins=" + Math.max(0, countHarvestedItem(drops, "pumpkin"));
        }
        if ("sugar_cane".equals(normalized)) {
            return "farm:sugar_cane:water_edges=" + Math.max(0, countWaterAdjacent(fieldBounds, serverWorld)) + ":stacked=" + Math.max(0, countStackedBlock(fieldBounds, serverWorld, Blocks.SUGAR_CANE));
        }
        if ("cactus".equals(normalized)) {
            return "farm:cactus:sand_bases=" + Math.max(0, countSupportedBy(fieldBounds, serverWorld, Blocks.CACTUS, Blocks.SAND, Blocks.RED_SAND)) + ":harvest=" + Math.max(0, countHarvestedItem(drops, "cactus"));
        }
        if ("cocoa".equals(normalized)) {
            return "farm:cocoa:mature_pods=" + Math.max(0, countMatureCocoaPods(fieldBounds, serverWorld)) + ":beans=" + Math.max(0, countHarvestedItem(drops, "cocoa_beans"));
        }
        if ("nether_wart".equals(normalized)) {
            return "farm:nether_wart:soulsand=" + Math.max(0, countSupportedBy(fieldBounds, serverWorld, Blocks.NETHER_WART, Blocks.SOUL_SAND)) + ":wart=" + Math.max(0, countHarvestedItem(drops, "nether_wart"));
        }
        return "";
    }

    private int countNearbyMelonStems(FieldBounds fieldBounds, ServerWorld serverWorld) {
        if (fieldBounds == null || fieldBounds.area() <= 0 || serverWorld == null) {
            return 0;
        }
        int count = 0;
        for (BlockPos pos : BlockPos.iterate(fieldBounds.min().add(-1, 0, -1), fieldBounds.max().add(1, 1, 1))) {
            if (serverWorld.getBlockState(pos).isOf(Blocks.ATTACHED_MELON_STEM) || serverWorld.getBlockState(pos).isOf(Blocks.MELON_STEM)) {
                count++;
            }
        }
        return count;
    }

    private int countHarvestedMelons(List<ItemStack> drops) {
        if (drops == null || drops.isEmpty()) {
            return 0;
        }
        return drops.stream()
            .filter(stack -> !stack.isEmpty())
            .filter(stack -> Registries.ITEM.getId(stack.getItem()).getPath().equals("melon_slice"))
            .mapToInt(ItemStack::getCount)
            .sum();
    }

    private int countNearbyPumpkinStems(FieldBounds fieldBounds, ServerWorld serverWorld) {
        if (fieldBounds == null || fieldBounds.area() <= 0 || serverWorld == null) {
            return 0;
        }
        int count = 0;
        for (BlockPos pos : BlockPos.iterate(fieldBounds.min().add(-1, 0, -1), fieldBounds.max().add(1, 1, 1))) {
            if (serverWorld.getBlockState(pos).isOf(Blocks.ATTACHED_PUMPKIN_STEM) || serverWorld.getBlockState(pos).isOf(Blocks.PUMPKIN_STEM)) {
                count++;
            }
        }
        return count;
    }

    private int countStackedBlock(FieldBounds fieldBounds, ServerWorld serverWorld, net.minecraft.block.Block block) {
        if (fieldBounds == null || fieldBounds.area() <= 0 || serverWorld == null || block == null) {
            return 0;
        }
        int count = 0;
        for (BlockPos pos : BlockPos.iterate(fieldBounds.min().add(-1, 0, -1), fieldBounds.max().add(1, 3, 1))) {
            if (serverWorld.getBlockState(pos).isOf(block) && serverWorld.getBlockState(pos.down()).isOf(block)) {
                count++;
            }
        }
        return count;
    }

    private int countWaterAdjacent(FieldBounds fieldBounds, ServerWorld serverWorld) {
        if (fieldBounds == null || fieldBounds.area() <= 0 || serverWorld == null) {
            return 0;
        }
        int count = 0;
        for (BlockPos pos : BlockPos.iterate(fieldBounds.min().add(-1, 0, -1), fieldBounds.max().add(1, 1, 1))) {
            if (!serverWorld.getBlockState(pos).isOf(Blocks.WATER)) {
                continue;
            }
            count++;
        }
        return count;
    }

    private int countSupportedBy(FieldBounds fieldBounds, ServerWorld serverWorld, net.minecraft.block.Block block, net.minecraft.block.Block... supports) {
        if (fieldBounds == null || fieldBounds.area() <= 0 || serverWorld == null || block == null || supports == null) {
            return 0;
        }
        int count = 0;
        for (BlockPos pos : BlockPos.iterate(fieldBounds.min().add(-1, 0, -1), fieldBounds.max().add(1, 2, 1))) {
            if (!serverWorld.getBlockState(pos).isOf(block)) {
                continue;
            }
            for (net.minecraft.block.Block support : supports) {
                if (serverWorld.getBlockState(pos.down()).isOf(support)) {
                    count++;
                    break;
                }
            }
        }
        return count;
    }

    private int countMatureCocoaPods(FieldBounds fieldBounds, ServerWorld serverWorld) {
        if (fieldBounds == null || fieldBounds.area() <= 0 || serverWorld == null) {
            return 0;
        }
        int count = 0;
        for (BlockPos pos : BlockPos.iterate(fieldBounds.min().add(-1, 0, -1), fieldBounds.max().add(1, 2, 1))) {
            BlockState state = serverWorld.getBlockState(pos);
            if (state.isOf(Blocks.COCOA) && state.contains(Properties.AGE_2) && state.get(Properties.AGE_2) >= 2) {
                count++;
            }
        }
        return count;
    }

    private int countHarvestedItem(List<ItemStack> drops, String itemId) {
        if (drops == null || drops.isEmpty() || itemId == null || itemId.isBlank()) {
            return 0;
        }
        return drops.stream()
            .filter(stack -> !stack.isEmpty())
            .filter(stack -> Registries.ITEM.getId(stack.getItem()).getPath().equals(itemId))
            .mapToInt(ItemStack::getCount)
            .sum();
    }

    private String currentSoilRecoveryStatus(BlockState soilState) {
        int retillCount = this.farmingSoilRecovery.needsRecovery(soilState);
        return retillCount <= 0 ? "" : this.farmingSoilRecovery.emitCode(retillCount);
    }

    private String currentSurplusStorageStatus(CompanionEntity companion, String itemType, int count) {
        if (!this.farmingSurplusStorage.shouldStore(count)) {
            return "";
        }
        BlockPos chestPos = findNearbyStorageContainer(companion);
        if (chestPos == null) {
            return "";
        }
        companion.getMemorySystem().rememberPointOfInterest("farm_storage", normalizeCropType(itemType), chestPos, companion.getWorld().getTime());
        return this.farmingSurplusStorage.emitCode(itemType, count, chestPos);
    }

    private String currentPatrolStatus(CompanionEntity companion, String... issueStatuses) {
        int fieldsChecked = this.farmingFieldManager.getManagedFields().size();
        if (fieldsChecked <= 0) {
            return "";
        }
        int issues = 0;
        for (String issueStatus : issueStatuses) {
            if (issueStatus != null && !issueStatus.isBlank()) {
                issues++;
            }
        }
        return this.farmingPatrol.emitCode(this.farmingPatrol.summarize(fieldsChecked, issues));
    }

    private String currentFieldComparisonStatus(CompanionEntity companion, FieldBounds fieldBounds, String cropType, int actualYield) {
        if (companion == null || fieldBounds == null || fieldBounds.area() <= 0) {
            return "";
        }
        FarmingFieldManager.ManagedField comparisonField = this.farmingFieldManager.getManagedFields().stream()
            .filter(field -> !field.bounds().equals(fieldBounds))
            .max(Comparator.comparingInt(field -> field.bounds().area()))
            .orElse(null);
        if (comparisonField == null) {
            return "";
        }
        int currentYield = actualYield > 0 ? actualYield : this.farmingYieldPredictor.predictYield(fieldBounds, cropType);
        int comparisonYield = this.farmingYieldPredictor.predictYield(comparisonField.bounds(), comparisonField.cropType());
        int currentDryBlocks = inspectIrrigation(companion, fieldBounds).dryBlocks();
        int comparisonDryBlocks = inspectIrrigation(companion, comparisonField.bounds()).dryBlocks();
        return this.farmingFieldComparator.emitCode(
            this.farmingFieldComparator.compare(
                fieldBounds,
                currentYield,
                currentDryBlocks,
                comparisonField.bounds(),
                comparisonYield,
                comparisonDryBlocks
            )
        );
    }

    private String currentRetirementStatus(CompanionEntity companion, FieldBounds fieldBounds, String cropType, int actualYield) {
        if (companion == null || fieldBounds == null || fieldBounds.area() <= 0) {
            return "";
        }
        int yield = actualYield > 0 ? actualYield : this.farmingYieldPredictor.predictYield(fieldBounds, cropType);
        double efficiency = this.farmingFieldComparator.score(fieldBounds, yield, inspectIrrigation(companion, fieldBounds).dryBlocks());
        this.farmingFieldRetirement.recordEfficiency(fieldBounds, efficiency);
        return this.farmingFieldRetirement.shouldRetire(fieldBounds) ? this.farmingFieldRetirement.emitCode(fieldBounds) : "";
    }

    private String currentAccelerationStatus(CompanionEntity companion, FieldBounds fieldBounds) {
        if (companion == null || fieldBounds == null || fieldBounds.area() <= 0) {
            return "";
        }
        int darkSpots = companion.getWorld() instanceof ServerWorld serverWorld
            ? inspectLighting(serverWorld, fieldBounds).darkSpots()
            : 0;
        FarmingGrowthAccelerator.AccelerationPlan plan = this.farmingGrowthAccelerator.plan(
            hasBoneMeal(this.inventoryController),
            darkSpots,
            inspectIrrigation(companion, fieldBounds).dryBlocks()
        );
        return "maintain".equals(plan.strategy()) ? "" : this.farmingGrowthAccelerator.emitCode(plan);
    }

    private String currentSecurityStatus(CompanionEntity companion, FieldBounds fieldBounds) {
        if (companion == null || fieldBounds == null || fieldBounds.area() <= 0 || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return "";
        }
        int score = this.farmingSecuritySystem.getSecurityScore(
            fieldBounds,
            countMissingFences(companion, fieldBounds),
            inspectLighting(serverWorld, fieldBounds).darkSpots(),
            !this.farmingFieldManager.getManagedFields().isEmpty()
        );
        return score >= 70 ? "" : this.farmingSecuritySystem.emitCode(score);
    }

    private String currentWeatherPrepStatus(CompanionEntity companion, FieldBounds fieldBounds) {
        if (companion == null || fieldBounds == null || fieldBounds.area() <= 0 || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return "";
        }
        FarmingWeatherPrep.WeatherPlan plan = this.farmingWeatherPrep.plan(serverWorld.isRaining(), inspectIrrigation(companion, fieldBounds).dryBlocks());
        return "stable".equals(plan.mode()) ? "" : this.farmingWeatherPrep.emitCode(plan);
    }

    private String currentAnimalProofStatus(CompanionEntity companion, FieldBounds fieldBounds) {
        if (companion == null || fieldBounds == null || fieldBounds.area() <= 0) {
            return "";
        }
        FarmingAnimalProofing.AnimalProofReport report = this.farmingAnimalProofing.inspect(countMissingFences(companion, fieldBounds), true);
        return report.fenced() && report.gated() ? "" : this.farmingAnimalProofing.emitCode(report);
    }

    private String currentAreaOptimizationStatus() {
        int dailyDemand = (int) Math.ceil(DEFAULT_DAILY_CONSUMPTION);
        return this.farmingAreaOptimizer.emitCode(dailyDemand, this.farmingAreaOptimizer.calculateOptimalArea(dailyDemand, averageYieldPerBlock()));
    }

    private String tickFarmRealismSupport(CompanionEntity companion) {
        long currentTick = Math.max(0L, companion.getWorld().getTime());
        if (this.lastFarmRealismTick != Long.MIN_VALUE && currentTick - this.lastFarmRealismTick < FARMING_TICK_INTERVAL) {
            return "";
        }
        this.lastFarmRealismTick = currentTick;
        String autoHarvestStatus = autoHarvestRoutine(companion);
        if (!autoHarvestStatus.isBlank()) {
            return autoHarvestStatus;
        }
        String weatherStatus = handleFarmWeather(companion);
        if (!weatherStatus.isBlank()) {
            return weatherStatus;
        }
        String irrigationStatus = currentTick % IRRIGATION_CHECK_INTERVAL == 0L ? placeIrrigationWater(companion) : "";
        if (!irrigationStatus.isBlank()) {
            return irrigationStatus;
        }
        String fenceStatus = currentTick % FENCE_CHECK_INTERVAL == 0L ? checkFarmFence(companion) : "";
        if (!fenceStatus.isBlank()) {
            return fenceStatus;
        }
        String lightingStatus = currentTick % FENCE_CHECK_INTERVAL == 0L ? manageFarmLighting(companion) : "";
        if (!lightingStatus.isBlank()) {
            return lightingStatus;
        }
        String storeStatus = autoStoreHarvest(companion);
        if (!storeStatus.isBlank()) {
            return storeStatus;
        }
        String reserveStatus = reserveAnimalFeed(companion);
        if (!reserveStatus.isBlank()) {
            return reserveStatus;
        }
        String tradeReserveStatus = reserveTradeCrops(companion);
        if (!tradeReserveStatus.isBlank()) {
            return tradeReserveStatus;
        }
        String seedStatus = manageSeedStock(companion);
        if (!seedStatus.isBlank()) {
            return seedStatus;
        }
        if (this.lastFarmHealthTick == Long.MIN_VALUE || currentTick - this.lastFarmHealthTick >= FARM_HEALTH_CHECK_INTERVAL) {
            this.lastFarmHealthTick = currentTick;
            return performFarmHealthCheck(companion);
        }
        getFarmStats(currentTick);
        return "";
    }

    private String autoHarvestRoutine(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return "";
        }
        FieldBounds fieldBounds = this.farmingFieldManager.getManagedFields().stream()
            .max(Comparator.comparingInt(field -> field.bounds().area()))
            .map(FarmingFieldManager.ManagedField::bounds)
            .orElseGet(() -> detectFieldBounds(companion.getBlockPos(), serverWorld));
        int totalCrops = this.farmingMaturityMap.getTrackedCropCount(fieldBounds, serverWorld);
        if (totalCrops <= 0) {
            return "";
        }
        int matureCount = this.farmingMaturityMap.getMatureCount(fieldBounds, serverWorld);
        double ratio = matureCount / (double) Math.max(1, totalCrops);
        if (ratio < AUTO_HARVEST_TRIGGER_RATIO) {
            return "";
        }
        companion.getBehaviorSettings().setRequestedFarmingAction("harvest_ripe");
        recordFarmEvent("auto_harvest", "field", matureCount);
        return "farm:auto_harvest:ratio=" + Math.round(ratio * 100.0D);
    }

    private String handleFarmWeather(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return "";
        }
        if (serverWorld.isThundering()) {
            recordFarmEvent("weather", "storm", 1);
            return "farm:weather:storm_defense";
        }
        if (serverWorld.isRaining()) {
            return "farm:weather:rain_irrigation_skip";
        }
        return "";
    }

    private String placeIrrigationWater(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return "";
        }
        if (this.inventoryController.countMatchingTarget("water_bucket") <= 0) {
            return "";
        }
        FieldBounds fieldBounds = this.farmingFieldManager.getManagedFields().stream()
            .max(Comparator.comparingInt(field -> field.bounds().area()))
            .map(FarmingFieldManager.ManagedField::bounds)
            .orElseGet(() -> detectFieldBounds(companion.getBlockPos(), serverWorld));
        FarmingIrrigationChecker.IrrigationReport report = inspectIrrigation(companion, fieldBounds);
        if (report.dryBlocks() <= 0) {
            return "";
        }
        BlockPos waterPos = chooseIrrigationWaterPlacement(companion, fieldBounds);
        if (waterPos == null) {
            return "";
        }
        List<ItemStack> waterBuckets = this.inventoryController.extractMatchingStacks("water_bucket", 1);
        if (waterBuckets.isEmpty()) {
            return "";
        }
        serverWorld.setBlockState(waterPos, Blocks.WATER.getDefaultState());
        this.inventoryController.add(new ItemStack(Items.BUCKET));
        companion.swingHand(Hand.MAIN_HAND);
        recordFarmEvent("irrigation", "water", 1);
        return "farm:irrigation:placed=" + formatPos(waterPos);
    }

    private BlockPos chooseIrrigationWaterPlacement(CompanionEntity companion, FieldBounds fieldBounds) {
        if (companion == null || fieldBounds == null || fieldBounds.area() <= 0) {
            return null;
        }
        Set<BlockPos> farmland = collectFieldFarmland(companion, fieldBounds);
        Set<BlockPos> water = collectFieldWaterSources(companion, fieldBounds);
        FarmingWaterSourceOptimizer.WaterPlan plan = this.farmingWaterSourceOptimizer.plan(farmland, water);
        for (BlockPos anchor : plan.sources()) {
            BlockPos placement = resolveWaterPlacement(companion, anchor);
            if (placement != null) {
                return placement;
            }
        }
        for (BlockPos farmlandPos : farmland) {
            BlockPos placement = resolveWaterPlacement(companion, farmlandPos);
            if (placement != null) {
                return placement;
            }
        }
        return null;
    }

    private String checkFarmFence(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return "";
        }
        if (this.inventoryController.countMatchingTarget("fence") <= 0) {
            return "";
        }
        FieldBounds fieldBounds = this.farmingFieldManager.getManagedFields().stream()
            .max(Comparator.comparingInt(field -> field.bounds().area()))
            .map(FarmingFieldManager.ManagedField::bounds)
            .orElseGet(() -> detectFieldBounds(companion.getBlockPos(), serverWorld));
        if (countMissingFences(companion, fieldBounds) <= 0) {
            return "";
        }
        BlockPos repairPos = findFenceRepairSpot(companion, fieldBounds);
        if (repairPos == null) {
            return "";
        }
        List<ItemStack> fences = this.inventoryController.extractMatchingStacks("fence", 1);
        if (fences.isEmpty()) {
            return "";
        }
        serverWorld.setBlockState(repairPos, Blocks.OAK_FENCE.getDefaultState());
        companion.swingHand(Hand.MAIN_HAND);
        recordFarmEvent("fence", "repair", 1);
        return "farm:fence_gap:" + Math.max(0, countMissingFences(companion, fieldBounds) - 1);
    }

    private void tickCheckFence(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            clear(companion);
            return;
        }
        if (travelToRememberedFarm(companion, "check_fence")) {
            return;
        }
        BlockPos anchor = rememberedFarmAnchor(companion, companion.getBlockPos());
        if (anchor != null && companion.squaredDistanceTo(anchor.getX() + 0.5D, anchor.getY(), anchor.getZ() + 0.5D) > 64.0D) {
            if (!startFarmTravel(companion, anchor, "check_fence", 1.0D)) {
                recordFailure(companion, "farm:travel:check_fence:blocked");
                clear(companion);
            }
            return;
        }
        FieldBounds fieldBounds = detectFieldBounds(anchor == null ? companion.getBlockPos() : anchor, serverWorld);
        if (fieldBounds.area() <= 0) {
            recordFailure(companion, "farm:no_farmland");
            clear(companion);
            return;
        }
        int missingSides = countMissingFences(companion, fieldBounds);
        if (missingSides <= 0) {
            String summary = "farm:fence:ok";
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
            companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
            updateFarmDialogueReply(companion, "farm.fence_ok", "dialogue:farm:fence_ok");
            clear(companion);
            return;
        }
        if (this.inventoryController.countMatchingTarget("fence") <= 0) {
            recordFailure(companion, "farm:no_fence_material");
            clear(companion);
            return;
        }
        String summary = firstNonBlank(checkFarmFence(companion), currentFenceStatus(companion, fieldBounds));
        if (summary.isBlank()) {
            recordFailure(companion, "farm:fence:repair_failed");
            clear(companion);
            return;
        }
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(true, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary(summary);
        updateFarmDialogueReply(companion, "farm.fence_repaired", "dialogue:farm:fence_repaired");
        clear(companion);
    }

    private BlockPos findFenceRepairSpot(CompanionEntity companion, FieldBounds fieldBounds) {
        for (BlockPos pos : BlockPos.iterate(fieldBounds.min().add(-1, 0, -1), fieldBounds.max().add(1, 1, 1))) {
            boolean boundary = pos.getX() == fieldBounds.min().getX() - 1
                || pos.getX() == fieldBounds.max().getX() + 1
                || pos.getZ() == fieldBounds.min().getZ() - 1
                || pos.getZ() == fieldBounds.max().getZ() + 1;
            if (!boundary) {
                continue;
            }
            if (companion.getWorld().getBlockState(pos).isAir() && !companion.getWorld().getBlockState(pos.down()).isAir()) {
                return pos.toImmutable();
            }
        }
        return null;
    }

    private String manageFarmLighting(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return "";
        }
        if (this.inventoryController.countMatchingTarget("torch") <= 0) {
            return "";
        }
        FieldBounds fieldBounds = this.farmingFieldManager.getManagedFields().stream()
            .max(Comparator.comparingInt(field -> field.bounds().area()))
            .map(FarmingFieldManager.ManagedField::bounds)
            .orElseGet(() -> detectFieldBounds(companion.getBlockPos(), serverWorld));
        FarmingLightManager.LightingReport report = inspectLighting(serverWorld, fieldBounds);
        if (report.darkSpots() <= 0) {
            return "";
        }
        BlockPos placement = findTorchPlacement(companion, fieldBounds);
        if (placement == null) {
            return "";
        }
        List<ItemStack> torches = this.inventoryController.extractMatchingStacks("torch", 1);
        if (torches.isEmpty()) {
            return "";
        }
        serverWorld.setBlockState(placement, Blocks.TORCH.getDefaultState());
        companion.swingHand(Hand.MAIN_HAND);
        recordFarmEvent("light", "torch", 1);
        return "farm:lighting:placed=" + formatPos(placement);
    }

    private BlockPos findTorchPlacement(CompanionEntity companion, FieldBounds fieldBounds) {
        for (BlockPos pos : BlockPos.iterate(fieldBounds.min(), fieldBounds.max().up())) {
            if (!companion.getWorld().getBlockState(pos).isAir()) {
                continue;
            }
            if (companion.getWorld().getLightLevel(pos) >= MIN_FARM_LIGHT) {
                continue;
            }
            if (Math.floorMod(pos.getX() + pos.getZ(), FARM_TORCH_SPACING) != 0) {
                continue;
            }
            if (!companion.getWorld().getBlockState(pos.down()).isAir()) {
                return pos.toImmutable();
            }
        }
        return null;
    }

    private String autoStoreHarvest(CompanionEntity companion) {
        BlockPos chestPos = findNearbyStorageContainer(companion);
        if (chestPos == null) {
            return "";
        }
        BlockEntity blockEntity = companion.getWorld().getBlockEntity(chestPos);
        if (!(blockEntity instanceof Inventory inventory)) {
            return "";
        }
        boolean moved = false;
        for (String crop : List.of("wheat", "carrot", "potato", "beetroot", "melon_slice", "pumpkin")) {
            int reserve = "wheat".equals(crop) || "carrot".equals(crop) ? ANIMAL_FEED_RESERVE : 0;
            int tradeReserve = reserveTradeTarget(crop);
            int keep = Math.max(reserve, tradeReserve);
            int available = this.inventoryController.countMatchingTarget(crop);
            int storeCount = Math.max(0, available - Math.max(AUTO_STORE_THRESHOLD, keep));
            if (storeCount <= 0) {
                continue;
            }
            moved |= this.inventoryController.storeMatchingInInventory(inventory, crop, storeCount);
        }
        if (!moved) {
            return "";
        }
        recordFarmEvent("store", "harvest", 1);
        return "farm:store:container=" + formatPos(chestPos);
    }

    private String reserveAnimalFeed(CompanionEntity companion) {
        if (this.animalTaskController == null) {
            return "";
        }
        Map<String, Integer> feedInventory = new LinkedHashMap<>();
        feedInventory.put("wheat", Math.min(ANIMAL_FEED_RESERVE, this.inventoryController.countMatchingTarget("wheat")));
        feedInventory.put("carrot", Math.min(ANIMAL_FEED_RESERVE, this.inventoryController.countMatchingTarget("carrot")));
        feedInventory.put("potato", Math.min(ANIMAL_FEED_RESERVE, this.inventoryController.countMatchingTarget("potato")));
        feedInventory.put("wheat_seeds", Math.min(ANIMAL_FEED_RESERVE, this.inventoryController.countMatchingTarget("wheat_seeds")));
        String signal = this.animalTaskController.receiveFeedCropSignal(feedInventory);
        return signal.contains(":need=0") ? "" : signal;
    }

    private String reserveTradeCrops(CompanionEntity companion) {
        if (this.tradeTaskController == null) {
            return "";
        }
        for (String crop : List.of("wheat", "carrot", "potato", "beetroot")) {
            int available = this.inventoryController.countMatchingTarget(crop);
            int reserve = Math.max(ANIMAL_FEED_RESERVE, reserveTradeTarget(crop));
            int surplus = Math.max(0, available - reserve);
            if (surplus >= TRADE_CROP_RESERVE) {
                return this.tradeTaskController.registerSupplyCandidate(crop, surplus, "farm");
            }
        }
        return "";
    }

    private int reserveTradeTarget(String crop) {
        return switch (normalizeCropType(crop)) {
            case "wheat", "carrot", "potato", "beetroot" -> TRADE_CROP_RESERVE;
            default -> 0;
        };
    }

    private String manageSeedStock(CompanionEntity companion) {
        for (String seed : List.of("wheat_seeds", "beetroot_seeds")) {
            int count = this.inventoryController.countMatchingTarget(seed);
            if (count < 16) {
                return "farm:seed_stock:item=" + seed + ":count=" + count;
            }
        }
        return "";
    }

    private String performFarmHealthCheck(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return "";
        }
        for (FarmingFieldManager.ManagedField field : this.farmingFieldManager.getManagedFields()) {
            BlockPos fieldMin = field.bounds().min();
            if (!serverWorld.getBlockState(fieldMin).isOf(Blocks.FARMLAND) && !serverWorld.getBlockState(fieldMin.down()).isOf(Blocks.FARMLAND)) {
                return "farm:health:ghost_field=" + formatPos(fieldMin);
            }
        }
        FieldBounds bounds = this.farmingFieldManager.getManagedFields().stream()
            .max(Comparator.comparingInt(field -> field.bounds().area()))
            .map(FarmingFieldManager.ManagedField::bounds)
            .orElseGet(() -> detectFieldBounds(companion.getBlockPos(), serverWorld));
        if (inspectIrrigation(companion, bounds).dryBlocks() > 0) {
            return "farm:health:irrigation=degraded";
        }
        int waterSources = countWaterAdjacent(bounds, serverWorld);
        int lightLevel = sampleLightLevel(companion, bounds);
        boolean hasFence = countMissingFences(companion, bounds) <= 0;
        int cropCount = this.farmingMaturityMap.getTrackedCropCount(bounds, serverWorld);
        int deadCrops = countWeeds(companion, bounds);
        return this.farmingSystemHealthCheck.check(waterSources, lightLevel, hasFence, cropCount, deadCrops);
    }

    private int collectHarvestDrops(CompanionEntity companion, BlockPos center) {
        int collected = 0;
        for (ItemEntity item : companion.getWorld().getEntitiesByClass(
            ItemEntity.class,
            companion.getBoundingBox().expand(HARVEST_PICKUP_RANGE),
            entity -> entity.isAlive()
                && !entity.getStack().isEmpty()
                && entity.getBlockPos().isWithinDistance(center, HARVEST_PICKUP_RANGE)
                && companion.canSee(entity)
        )) {
            this.inventoryController.add(item.getStack().copy());
            collected += Math.max(0, item.getStack().getCount());
            item.discard();
        }
        return collected;
    }

    private void recordFarmEvent(String eventType, String target, int quantity) {
        String normalizedEvent = eventType == null || eventType.isBlank() ? "event" : normalizeCropType(eventType);
        String normalizedTarget = target == null || target.isBlank() ? "field" : normalizeCropType(target);
        this.lastFarmEvent = "farm:event:type=" + normalizedEvent + ":target=" + normalizedTarget + ":count=" + Math.max(0, quantity);
        if ("harvest".equals(normalizedEvent) && quantity >= 64) {
            this.lastFarmEmotion = "farm:emotion=happy";
        } else if ("plant".equals(normalizedEvent) || "auto_harvest".equals(normalizedEvent)) {
            this.lastFarmEmotion = "farm:emotion=proud";
        } else if ("weather".equals(normalizedEvent)) {
            this.lastFarmEmotion = "farm:emotion=alert";
        }
    }

    private String formatPos(BlockPos pos) {
        if (pos == null) {
            return "0,0,0";
        }
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private boolean startFarmTravel(CompanionEntity companion, BlockPos targetPos, String action, double speed) {
        if (companion == null || targetPos == null || companion.getWorld() == null) {
            return false;
        }
        long currentTick = Math.max(0L, companion.getWorld().getTime());
        int hostileCount = countVisibleFarmTravelHostiles(companion, targetPos, FARM_TRAVEL_HOSTILE_RANGE);
        boolean nightTravel = isNightTime(currentTick);
        int foodStock = countCookedFoodStock();
        double adjustedSpeed = adjustedFarmTravelSpeed(speed, hostileCount, nightTravel, foodStock);
        boolean started = companion.getNavigation().startMovingTo(targetPos.getX() + 0.5D, targetPos.getY(), targetPos.getZ() + 0.5D, adjustedSpeed);
        int etaSeconds = estimateTravelSeconds(companion.getBlockPos(), targetPos);
        String risk = farmTravelRisk(hostileCount, nightTravel, foodStock);
        String status = started
            ? "farm:travel:action="
                + action
                + ":target="
                + formatPos(targetPos)
                + ":eta="
                + etaSeconds
                + ":risk="
                + risk
                + ":night="
                + nightTravel
                + ":hostiles="
                + hostileCount
                + ":food="
                + foodStock
                + ":speed="
                + String.format(Locale.ROOT, "%.2f", adjustedSpeed)
            : "farm:travel:action="
                + action
                + ":target="
                + formatPos(targetPos)
                + ":blocked=true"
                + ":risk="
                + risk
                + ":night="
                + nightTravel
                + ":hostiles="
                + hostileCount;
        if (currentTick - this.lastTravelReportTick >= TRAVEL_REPORT_INTERVAL || !started) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(status);
            companion.getMemorySystem().record(MemoryEventType.OBSERVATION, status, 1, currentTick, targetPos);
            this.lastTravelReportTick = currentTick;
        }
        return started;
    }

    private boolean hasBlockLineOfSight(CompanionEntity companion, BlockPos pos) {
        if (companion == null || pos == null || companion.getWorld() == null) {
            return false;
        }
        Vec3d eye = companion.getEyePos();
        Vec3d center = Vec3d.ofCenter(pos);
        BlockHitResult hit = companion.getWorld().raycast(new RaycastContext(
            eye,
            center,
            RaycastContext.ShapeType.COLLIDER,
            RaycastContext.FluidHandling.NONE,
            companion
        ));
        return hit.getType() == HitResult.Type.MISS || pos.equals(hit.getBlockPos());
    }

    private static int estimateTravelSeconds(BlockPos from, BlockPos to) {
        if (from == null || to == null) {
            return 0;
        }
        double distance = Math.sqrt(from.getSquaredDistance(to));
        return (int) Math.max(1L, Math.round(distance / BLOCKS_PER_SECOND));
    }

    private int countVisibleFarmTravelHostiles(CompanionEntity companion, BlockPos targetPos, double range) {
        if (companion == null || companion.getWorld() == null) {
            return 0;
        }
        return companion.getWorld().getEntitiesByClass(
            HostileEntity.class,
            companion.getBoundingBox().expand(range),
            hostile -> hostile != null
                && hostile.isAlive()
                && companion.canSee(hostile)
                && (targetPos == null || hostile.getBlockPos().isWithinDistance(targetPos, range))
        ).size();
    }

    private static double adjustedFarmTravelSpeed(double baseSpeed, int hostileCount, boolean nightTravel, int foodStock) {
        double adjusted = Math.max(0.55D, baseSpeed);
        if (hostileCount >= 3 || (nightTravel && foodStock <= 0)) {
            return Math.min(adjusted, FARM_TRAVEL_DANGER_SPEED);
        }
        if (hostileCount > 0 || nightTravel || foodStock <= EMERGENCY_FOOD_THRESHOLD) {
            return Math.min(adjusted, FARM_TRAVEL_CAUTION_SPEED);
        }
        return adjusted;
    }

    private static String farmTravelRisk(int hostileCount, boolean nightTravel, int foodStock) {
        if (hostileCount >= 3 || (nightTravel && foodStock <= 0)) {
            return "danger";
        }
        if (hostileCount > 0 || nightTravel || foodStock <= EMERGENCY_FOOD_THRESHOLD) {
            return "caution";
        }
        return "steady";
    }

    private boolean hasWaterWithinRange(CompanionEntity companion, BlockPos center, int range) {
        if (companion == null || companion.getWorld() == null || center == null) {
            return false;
        }
        int safeRange = Math.max(1, range);
        for (BlockPos pos : BlockPos.iterate(center.add(-safeRange, -1, -safeRange), center.add(safeRange, 1, safeRange))) {
            if (companion.getWorld().getBlockState(pos).isOf(Blocks.WATER)) {
                return true;
            }
        }
        return false;
    }

    private String harvestedTypeForReplant(BlockState state) {
        return normalizeCropType(cropTypeFor(state));
    }

    private String currentSpecialAgricultureStatus(CompanionEntity companion, String requestedTarget, FieldBounds fieldBounds) {
        if (companion == null) {
            return "";
        }
        String target = normalizeCropType(requestedTarget);
        if (target.isBlank() || "crop".equals(target)) {
            return "";
        }
        if ("mushroom".equals(target) || "brown_mushroom".equals(target) || "red_mushroom".equals(target)) {
            MushroomFarmSystem.MushroomReport report = this.mushroomFarmSystem.inspect(sampleLightLevel(companion, fieldBounds), hasMatchingBlock(companion, fieldBounds, "mycelium"));
            return this.mushroomFarmSystem.emitCode(report);
        }
        if ("tree".equals(target) || target.contains("sapling") || target.contains("log")) {
            return "farm:tree:saplings=" + Math.max(0, countMatchingBlock(companion, fieldBounds, "sapling")) + ":logs=" + Math.max(0, countMatchingBlock(companion, fieldBounds, "_log"));
        }
        if ("flower".equals(target) || target.contains("flower") || target.contains("tulip") || target.contains("dandelion")) {
            return "farm:flower:varieties=" + Math.max(0, countFlowerVarieties(companion, fieldBounds)) + ":dyeable=" + Math.max(0, countDyeableFlowers(companion, fieldBounds));
        }
        if ("kelp".equals(target)) {
            return "farm:kelp:water_depth=" + Math.max(0, sampleWaterDepth(companion, fieldBounds)) + ":harvest=" + Math.max(0, countMatchingBlock(companion, fieldBounds, "kelp"));
        }
        if ("bamboo".equals(target)) {
            return "farm:bamboo:stalks=" + Math.max(0, countMatchingBlock(companion, fieldBounds, "bamboo")) + ":height=" + Math.max(0, tallestColumn(companion, fieldBounds, "bamboo"));
        }
        if ("sweet_berry".equals(target) || "berry".equals(target)) {
            return "farm:berry:ripe=" + Math.max(0, countMatchingBlock(companion, fieldBounds, "sweet_berry_bush")) + ":thorn_risk=" + hasHazardousBush(companion, fieldBounds);
        }
        if ("dripleaf".equals(target) || "big_dripleaf".equals(target) || "small_dripleaf".equals(target)) {
            return "farm:dripleaf:small=" + Math.max(0, countMatchingBlock(companion, fieldBounds, "small_dripleaf"))
                + ":big=" + Math.max(0, countMatchingBlock(companion, fieldBounds, "big_dripleaf"));
        }
        if ("glow_berry".equals(target) || target.contains("cave_vines")) {
            return "farm:glow_berry:berries=" + Math.max(0, countGlowBerryBerries(companion, fieldBounds)) + ":light=" + Math.max(0, sampleLightLevel(companion, fieldBounds));
        }
        if ("moss".equals(target)) {
            return "farm:moss:spread=" + Math.max(0, countMatchingBlock(companion, fieldBounds, "moss_block")) + ":bonemeal=" + hasBoneMeal(this.inventoryController);
        }
        return "";
    }

    private String currentFarmHealthStatus(String... statuses) {
        int alerts = 0;
        if (statuses != null) {
            for (String status : statuses) {
                if (status != null && !status.isBlank()) {
                    alerts++;
                }
            }
        }
        int score = this.farmingSystemHealthCheck.calculateScore(alerts, this.farmingFieldManager.getManagedFields().size(), true);
        return alerts <= 0 ? "" : this.farmingSystemHealthCheck.emitCode(score, alerts);
    }

    private String currentManagerStatus(CompanionEntity companion, String... farmingSignals) {
        if (companion == null || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return "";
        }
        return this.farmingAIManager.emitCode(
            this.farmingAIManager.summarize(this.farmingAIManager.tick(companion, serverWorld), farmingSignals)
        );
    }

    private String currentCreatePlantPipelineStatus(boolean hasFarmland, boolean hasSeeds) {
        return this.farmCreationPlantPipeline.emitCode(this.farmCreationPlantPipeline.stage(hasFarmland, hasSeeds), 0);
    }

    private String currentSeedRestockPipelineStatus(String cropType, int emptyFarmlandCount, int seedCount, boolean tradeAvailable) {
        boolean shortage = hasSeedShortage(emptyFarmlandCount, seedCount);
        if (!shortage) {
            return "";
        }
        return this.seedRestockPipeline.emitCode(
            cropType,
            this.seedRestockPipeline.stage(true, tradeAvailable),
            computeSeedShortage(emptyFarmlandCount, seedCount)
        );
    }

    private String currentHarvestStoragePipelineStatus(String sortedHarvestStatus, String surplusStorageStatus) {
        return this.harvestStoragePipeline.emitCode(
            this.harvestStoragePipeline.stage(true, !blankToEmpty(sortedHarvestStatus).isBlank(), !blankToEmpty(surplusStorageStatus).isBlank())
        );
    }

    private String currentSurplusTradePipelineStatus(String cropType, int count, boolean tradeReady) {
        if (!this.farmingSurplusStorage.shouldStore(count) && !tradeReady) {
            return "";
        }
        return this.surplusTradePipeline.emitCode(cropType, this.surplusTradePipeline.stage(true, tradeReady));
    }

    private BlockPos findNearbyStorageContainer(CompanionEntity companion) {
        if (companion == null) {
            return null;
        }
        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-6, -2, -6), center.add(6, 2, 6))) {
            net.minecraft.block.entity.BlockEntity blockEntity = companion.getWorld().getBlockEntity(pos);
            if (blockEntity instanceof net.minecraft.block.entity.ChestBlockEntity
                || blockEntity instanceof net.minecraft.block.entity.BarrelBlockEntity) {
                return pos.toImmutable();
            }
        }
        return null;
    }

    private BlockPos findNearbyGrowingCrop(CompanionEntity companion, String target) {
        BlockPos center = companion.getBlockPos();
        List<BlockPos> growing = new ArrayList<>();
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 2, 4))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (!(state.getBlock() instanceof CropBlock crop) || !matchesCropTarget(state, target)) {
                continue;
            }
            String cropType = cropTypeFor(state);
            if (!this.harvestTimingOptimizer.isReady(cropType, crop.getAge(state)) && hasBlockLineOfSight(companion, pos)) {
                growing.add(pos.toImmutable());
            }
        }
        if (growing.isEmpty()) {
            return null;
        }
        BlockPos[] bounds = computeFarmBounds(new HashSet<>(growing));
        List<BlockPos> path = this.farmingPathOptimizer.optimizePath(
            new FieldBounds(bounds[0], bounds[1], growing.size()),
            center
        );
        return path.stream().filter(growing::contains).findFirst().orElse(growing.getFirst());
    }

    private String currentSeedReserveStatus(String cropType, int remainingSeeds) {
        return this.farmingSeedManager.assess(remainingSeeds) == FarmingSeedManager.SeedLevel.STABLE
            ? ""
            : this.farmingSeedManager.emitCode(cropType, remainingSeeds);
    }

    private String currentIrrigationStatus(CompanionEntity companion, FieldBounds fieldBounds) {
        if (fieldBounds == null || fieldBounds.area() <= 0) {
            return "";
        }
        FarmingIrrigationChecker.IrrigationReport report = inspectIrrigation(companion, fieldBounds);
        if (report.dryBlocks() <= 0) {
            return "";
        }
        Set<BlockPos> farmland = collectFieldFarmland(companion, fieldBounds);
        Set<BlockPos> water = collectFieldWaterSources(companion, fieldBounds);
        FarmingIrrigationPlanner.IrrigationPlan plan = this.farmingIrrigationPlanner.plan(farmland, water);
        if (plan.placements() > 0) {
            return this.farmingIrrigationPlanner.emitCode(plan);
        }
        FarmingWaterSourceOptimizer.WaterPlan fallbackPlan = this.farmingWaterSourceOptimizer.plan(farmland, water);
        return !fallbackPlan.sources().isEmpty() ? this.farmingWaterSourceOptimizer.emitCode(fallbackPlan) : this.farmingIrrigationPlanner.fallbackCode(report);
    }

    private String currentFenceStatus(CompanionEntity companion, FieldBounds fieldBounds) {
        if (fieldBounds == null || fieldBounds.area() <= 0) {
            return "";
        }
        int missingSides = countMissingFences(companion, fieldBounds);
        return missingSides > 0 ? this.farmingFenceChecker.emitCode(missingSides) : "";
    }

    private String currentWeedStatus(CompanionEntity companion, FieldBounds fieldBounds) {
        if (fieldBounds == null || fieldBounds.area() <= 0) {
            return "";
        }
        int weeds = countWeeds(companion, fieldBounds);
        return weeds > 0 ? this.farmingWeedRemover.emitCode(weeds) : "";
    }

    private String currentMaturityStatus(ServerWorld world, FieldBounds fieldBounds) {
        if (world == null || fieldBounds == null || fieldBounds.area() <= 0) {
            return "";
        }
        int totalCrops = this.farmingMaturityMap.getTrackedCropCount(fieldBounds, world);
        if (totalCrops <= 0) {
            return "";
        }
        int matureCount = this.farmingMaturityMap.getMatureCount(fieldBounds, world);
        return matureCount >= totalCrops ? "" : this.farmingMaturityMap.emitCode(fieldBounds, matureCount, totalCrops);
    }

    private String sortedHarvestStatus(List<ItemStack> drops) {
        if (drops == null || drops.isEmpty()) {
            return "";
        }
        FarmingHarvestSorter.HarvestCategory dominant = drops.stream()
            .map(this.farmingHarvestSorter::sort)
            .max(Comparator.comparingInt(category -> switch (category) {
                case TRADE -> 4;
                case FOOD -> 3;
                case SEED -> 2;
                case CRAFT_MATERIAL -> 1;
            }))
            .orElse(FarmingHarvestSorter.HarvestCategory.CRAFT_MATERIAL);
        return this.farmingHarvestSorter.emitCode(dominant);
    }

    private Map<String, Integer> cookingInventorySnapshot() {
        Map<String, Integer> inventory = new LinkedHashMap<>();
        inventory.put("wheat", this.inventoryController.countMatchingTarget("wheat"));
        inventory.put("raw_beef", this.inventoryController.countMatchingTarget("raw_beef"));
        inventory.put("raw_porkchop", this.inventoryController.countMatchingTarget("raw_porkchop"));
        inventory.put("raw_chicken", this.inventoryController.countMatchingTarget("raw_chicken"));
        return inventory;
    }

    private Map<String, Integer> cropInventorySnapshot() {
        Map<String, Integer> inventory = new LinkedHashMap<>();
        inventory.put("wheat_seeds", this.inventoryController.countMatchingTarget("wheat_seeds"));
        inventory.put("beetroot_seeds", this.inventoryController.countMatchingTarget("beetroot_seeds"));
        inventory.put("carrot", this.inventoryController.countMatchingTarget("carrot"));
        inventory.put("potato", this.inventoryController.countMatchingTarget("potato"));
        return inventory;
    }

    private int countSeedStock() {
        return this.inventoryController.countMatchingTarget("wheat_seed")
            + this.inventoryController.countMatchingTarget("wheat_seeds")
            + this.inventoryController.countMatchingTarget("beetroot_seed")
            + this.inventoryController.countMatchingTarget("carrot")
            + this.inventoryController.countMatchingTarget("potato");
    }

    private int countRawFoodStock() {
        return this.inventoryController.countMatchingTarget("raw_beef")
            + this.inventoryController.countMatchingTarget("raw_porkchop")
            + this.inventoryController.countMatchingTarget("raw_chicken")
            + this.inventoryController.countMatchingTarget("wheat")
            + this.inventoryController.countMatchingTarget("carrot")
            + this.inventoryController.countMatchingTarget("potato");
    }

    private int countCookedFoodStock() {
        return this.inventoryController.countMatchingTarget("bread")
            + this.inventoryController.countMatchingTarget("cooked_beef")
            + this.inventoryController.countMatchingTarget("cooked_porkchop")
            + this.inventoryController.countMatchingTarget("cooked_chicken");
    }

    private static boolean isNightTime(long timeOfDay) {
        long normalized = Math.floorMod(timeOfDay, 24000L);
        return normalized >= 12000L && normalized <= 23000L;
    }

    private FarmingIrrigationChecker.IrrigationReport inspectIrrigation(CompanionEntity companion, FieldBounds fieldBounds) {
        if (companion == null || fieldBounds == null || fieldBounds.area() <= 0) {
            return new FarmingIrrigationChecker.IrrigationReport(0, 0);
        }
        Set<BlockPos> farmland = collectFieldFarmland(companion, fieldBounds);
        Set<BlockPos> water = collectFieldWaterSources(companion, fieldBounds);
        return this.farmingIrrigationChecker.inspect(farmland, water);
    }

    private Set<BlockPos> collectFieldFarmland(CompanionEntity companion, FieldBounds fieldBounds) {
        Set<BlockPos> farmland = new HashSet<>();
        if (companion == null || fieldBounds == null || fieldBounds.area() <= 0) {
            return farmland;
        }
        for (BlockPos pos : BlockPos.iterate(fieldBounds.min(), fieldBounds.max())) {
            if (companion.getWorld().getBlockState(pos).isOf(Blocks.FARMLAND)) {
                farmland.add(pos.toImmutable());
            }
        }
        return farmland;
    }

    private Set<BlockPos> collectFieldWaterSources(CompanionEntity companion, FieldBounds fieldBounds) {
        Set<BlockPos> water = new HashSet<>();
        if (companion == null || fieldBounds == null || fieldBounds.area() <= 0) {
            return water;
        }
        for (BlockPos pos : BlockPos.iterate(
            fieldBounds.min().add(-FarmingIrrigationChecker.WATER_RANGE, -1, -FarmingIrrigationChecker.WATER_RANGE),
            fieldBounds.max().add(FarmingIrrigationChecker.WATER_RANGE, 1, FarmingIrrigationChecker.WATER_RANGE)
        )) {
            if (companion.getWorld().getBlockState(pos).isOf(Blocks.WATER)) {
                water.add(pos.toImmutable());
            }
        }
        return water;
    }

    private BlockPos resolveWaterPlacement(CompanionEntity companion, BlockPos anchor) {
        if (companion == null || anchor == null) {
            return null;
        }
        for (BlockPos candidate : List.of(
            anchor,
            anchor.north(),
            anchor.south(),
            anchor.east(),
            anchor.west(),
            anchor.north().east(),
            anchor.north().west(),
            anchor.south().east(),
            anchor.south().west()
        )) {
            BlockState candidateState = companion.getWorld().getBlockState(candidate);
            if (!candidateState.isAir() || companion.getWorld().getBlockState(candidate.down()).isOf(Blocks.FARMLAND)) {
                continue;
            }
            return candidate.toImmutable();
        }
        return null;
    }

    private FarmingLightManager.LightingReport inspectLighting(ServerWorld serverWorld, FieldBounds fieldBounds) {
        if (serverWorld == null || fieldBounds == null || fieldBounds.area() <= 0) {
            return new FarmingLightManager.LightingReport(0, 0);
        }
        return this.farmingLightManager.inspect(fieldBounds, serverWorld);
    }

    private int countMissingFences(CompanionEntity companion, FieldBounds fieldBounds) {
        if (companion == null || fieldBounds == null || fieldBounds.area() <= 0) {
            return 0;
        }
        Set<BlockPos> fences = new HashSet<>();
        for (BlockPos pos : BlockPos.iterate(fieldBounds.min().add(-1, 0, -1), fieldBounds.max().add(1, 1, 1))) {
            String blockId = companion.getWorld().getBlockState(pos).getBlock().getTranslationKey();
            if (blockId.contains("fence")) {
                fences.add(pos.toImmutable());
            }
        }
        return this.farmingFenceChecker.countMissingSides(fieldBounds, fences);
    }

    private int countWeeds(CompanionEntity companion, FieldBounds fieldBounds) {
        if (companion == null || fieldBounds == null || fieldBounds.area() <= 0) {
            return 0;
        }
        Map<FarmingWeedRemover.BlockPosKey, String> blockStates = new LinkedHashMap<>();
        for (BlockPos pos : BlockPos.iterate(fieldBounds.min(), fieldBounds.max().up())) {
            if (!companion.getWorld().getBlockState(pos).isAir()) {
                String blockId = companion.getWorld().getBlockState(pos).getBlock().getTranslationKey();
                blockStates.put(FarmingWeedRemover.BlockPosKey.of(pos), blockId);
            }
        }
        return this.farmingWeedRemover.countWeeds(blockStates);
    }

    private double averageYieldPerBlock() {
        int totalArea = this.farmingFieldManager.getManagedFields().stream().mapToInt(field -> Math.max(1, field.bounds().area())).sum();
        if (totalArea <= 0) {
            return 1.0D;
        }
        return Math.max(0.25D, totalRecordedHarvest() / (double) totalArea);
    }

    private int countMatchingBlock(CompanionEntity companion, FieldBounds fieldBounds, String token) {
        if (companion == null || fieldBounds == null || fieldBounds.area() <= 0 || token == null || token.isBlank()) {
            return 0;
        }
        int count = 0;
        for (BlockPos pos : BlockPos.iterate(fieldBounds.min().add(-1, 0, -1), fieldBounds.max().add(1, 4, 1))) {
            String path = Registries.BLOCK.getId(companion.getWorld().getBlockState(pos).getBlock()).getPath();
            if (path.contains(token)) {
                count++;
            }
        }
        return count;
    }

    private boolean hasMatchingBlock(CompanionEntity companion, FieldBounds fieldBounds, String token) {
        return countMatchingBlock(companion, fieldBounds, token) > 0;
    }

    private int sampleLightLevel(CompanionEntity companion, FieldBounds fieldBounds) {
        if (companion == null || fieldBounds == null || fieldBounds.area() <= 0) {
            return 15;
        }
        BlockPos sample = fieldBounds.min().add(Math.max(0, (fieldBounds.max().getX() - fieldBounds.min().getX()) / 2), 1, Math.max(0, (fieldBounds.max().getZ() - fieldBounds.min().getZ()) / 2));
        return companion.getWorld().getLightLevel(sample);
    }

    private int sampleWaterDepth(CompanionEntity companion, FieldBounds fieldBounds) {
        if (companion == null || fieldBounds == null || fieldBounds.area() <= 0) {
            return 0;
        }
        int maxDepth = 0;
        for (BlockPos pos : BlockPos.iterate(fieldBounds.min().add(-1, -1, -1), fieldBounds.max().add(1, 4, 1))) {
            if (!companion.getWorld().getBlockState(pos).isOf(Blocks.WATER)) {
                continue;
            }
            int depth = 1;
            BlockPos cursor = pos.down();
            while (companion.getWorld().getBlockState(cursor).isOf(Blocks.WATER)) {
                depth++;
                cursor = cursor.down();
            }
            maxDepth = Math.max(maxDepth, depth);
        }
        return maxDepth;
    }

    private int tallestColumn(CompanionEntity companion, FieldBounds fieldBounds, String token) {
        if (companion == null || fieldBounds == null || fieldBounds.area() <= 0 || token == null || token.isBlank()) {
            return 0;
        }
        int tallest = 0;
        for (BlockPos base : BlockPos.iterate(fieldBounds.min().add(-1, 0, -1), fieldBounds.max().add(1, 0, 1))) {
            int height = 0;
            BlockPos cursor = base;
            while (height < 12) {
                String path = Registries.BLOCK.getId(companion.getWorld().getBlockState(cursor).getBlock()).getPath();
                if (!path.contains(token)) {
                    break;
                }
                height++;
                cursor = cursor.up();
            }
            tallest = Math.max(tallest, height);
        }
        return tallest;
    }

    private int countFlowerVarieties(CompanionEntity companion, FieldBounds fieldBounds) {
        if (companion == null || fieldBounds == null || fieldBounds.area() <= 0) {
            return 0;
        }
        Set<String> varieties = new HashSet<>();
        for (BlockPos pos : BlockPos.iterate(fieldBounds.min().add(-1, 0, -1), fieldBounds.max().add(1, 2, 1))) {
            String path = Registries.BLOCK.getId(companion.getWorld().getBlockState(pos).getBlock()).getPath();
            if (path.contains("flower") || path.contains("tulip") || path.contains("dandelion") || path.contains("orchid")) {
                varieties.add(path);
            }
        }
        return varieties.size();
    }

    private int countDyeableFlowers(CompanionEntity companion, FieldBounds fieldBounds) {
        if (companion == null || fieldBounds == null || fieldBounds.area() <= 0) {
            return 0;
        }
        int count = 0;
        for (BlockPos pos : BlockPos.iterate(fieldBounds.min().add(-1, 0, -1), fieldBounds.max().add(1, 2, 1))) {
            String path = Registries.BLOCK.getId(companion.getWorld().getBlockState(pos).getBlock()).getPath();
            if (path.contains("flower") || path.contains("tulip") || path.contains("dandelion") || path.contains("poppy")) {
                count++;
            }
        }
        return count;
    }

    private boolean hasHazardousBush(CompanionEntity companion, FieldBounds fieldBounds) {
        if (companion == null || fieldBounds == null || fieldBounds.area() <= 0) {
            return false;
        }
        for (BlockPos pos : BlockPos.iterate(fieldBounds.min().add(-1, 0, -1), fieldBounds.max().add(1, 2, 1))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            String path = Registries.BLOCK.getId(state.getBlock()).getPath();
            if (!path.contains("sweet_berry_bush")) {
                continue;
            }
            if (state.contains(Properties.AGE_3) && state.get(Properties.AGE_3) < 3) {
                return true;
            }
        }
        return false;
    }

    private int countGlowBerryBerries(CompanionEntity companion, FieldBounds fieldBounds) {
        if (companion == null || fieldBounds == null || fieldBounds.area() <= 0) {
            return 0;
        }
        int count = 0;
        for (BlockPos pos : BlockPos.iterate(fieldBounds.min().add(-1, 0, -1), fieldBounds.max().add(1, 4, 1))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            String path = Registries.BLOCK.getId(state.getBlock()).getPath();
            if (!(path.contains("cave_vines"))) {
                continue;
            }
            if (state.contains(Properties.BERRIES) && state.get(Properties.BERRIES)) {
                count++;
            }
        }
        return count;
    }

    private static String normalizeCropType(String cropType) {
        return cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(Locale.ROOT);
    }

    private static String normalizeCropType(BlockState state) {
        if (state == null || state.isAir()) {
            return "crop";
        }
        return normalizeCropType(Registries.BLOCK.getId(state.getBlock()).getPath());
    }

    private static String blankToEmpty(String value) {
        return value == null ? "" : value;
    }

    private String validateManagedFields(ServerWorld world, long currentTick) {
        if (world == null || currentTick - this.lastFieldIntegrityCheckTick < GHOST_FIELD_CHECK_INTERVAL) {
            return "";
        }
        this.lastFieldIntegrityCheckTick = currentTick;
        int removed = this.farmingFieldManager.pruneFields(field -> isGhostField(field, world));
        return removed <= 0 ? "" : "farm:field_integrity:removed=" + removed;
    }

    private boolean isGhostField(FarmingFieldManager.ManagedField field, ServerWorld world) {
        if (field == null || world == null || field.bounds() == null) {
            return true;
        }
        FieldBounds bounds = field.bounds();
        if (!isWithinWorldBounds(bounds.min()) || !isWithinWorldBounds(bounds.max())) {
            return true;
        }
        for (BlockPos pos : BlockPos.iterate(bounds.min(), bounds.max())) {
            if (world.getBlockState(pos).isOf(Blocks.FARMLAND)) {
                return false;
            }
        }
        return true;
    }

    private boolean isWithinWorldBounds(BlockPos pos) {
        if (pos == null) {
            return false;
        }
        return pos.getY() >= WORLD_MIN_Y && pos.getY() <= WORLD_MAX_Y;
    }

    private String notifyAnimalController() {
        if (this.animalTaskController == null) {
            return "";
        }
        Map<String, Integer> crops = new LinkedHashMap<>();
        crops.put("wheat", this.inventoryController.countMatchingTarget("wheat"));
        crops.put("carrot", this.inventoryController.countMatchingTarget("carrot"));
        crops.put("potato", this.inventoryController.countMatchingTarget("potato"));
        return this.animalTaskController.receiveFeedCropSignal(crops);
    }

    private String notifyTradeController() {
        if (this.tradeTaskController == null) {
            return "";
        }
        String status = "";
        Map<String, Integer> tradeCrops = new LinkedHashMap<>();
        tradeCrops.put("wheat", this.inventoryController.countMatchingTarget("wheat"));
        tradeCrops.put("carrot", this.inventoryController.countMatchingTarget("carrot"));
        tradeCrops.put("potato", this.inventoryController.countMatchingTarget("potato"));
        tradeCrops.put("beetroot", this.inventoryController.countMatchingTarget("beetroot"));
        for (Map.Entry<String, Integer> entry : tradeCrops.entrySet()) {
            if (entry.getValue() >= 32) {
                status = this.tradeTaskController.registerSupplyCandidate(entry.getKey(), entry.getValue(), "farming");
            }
        }
        return status;
    }
}
