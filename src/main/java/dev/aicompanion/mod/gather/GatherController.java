package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.behavior.AutonomyLevel;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import com.google.gson.JsonObject;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.learning.LearningSystemManager;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.StringJoiner;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.ai.pathing.PathNode;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public final class GatherController {
    private static final long SEARCH_IDLE_STALL_TICKS = 40L;
    private static final long SEARCH_ACTIVE_STALL_TICKS = 100L;
    private static final double SEARCH_ANCHOR_ARRIVAL_DISTANCE_SQ = 6.25D;
    private static final int GATHER_EXPLORE_HANDOFF_MISSED_TICKS = 20;
    private static final double ITEM_DETECT_RADIUS = 8.0D;
    private static final double MAX_PICKUP_DIST_FROM_PLAYER = 20.0D;
    private static final int PICKUP_COOLDOWN_TICKS = 2;
    private static final double XP_ORB_RADIUS = 5.0D;
    private static final double PLAYER_XP_PRIORITY_DIST = 3.0D;
    private static final int RESOURCE_SCAN_RADIUS = 8;
    private static final double GATHER_DANGER_RADIUS = 12.0D;
    private static final long ORGANIZE_INTERVAL = 6000L;
    private static final int ORGANIZE_PAUSE_TICKS = 5;
    private static final int JUNK_ITEM_THRESHOLD = 128;
    private static final int CHEST_SEARCH_RADIUS = 16;
    private static final double CHEST_INTERACT_RANGE = 4.0D;
    private static final int MAX_CHEST_MEMORIES = 20;
    private static final int MAX_CATEGORY_CHESTS = 5;
    private static final int MAX_TREE_HEIGHT = 30;
    private static final double GIVE_DISTANCE = 2.0D;
    private static final long GIVE_RETRY_TICKS = 60L;
    private static final int GIVE_MAX_RETRIES = 3;
    private static final double MAX_GATHER_RANGE = 30.0D;
    private static final double GATHER_EAT_HP = 0.5D;
    private static final long OWNER_SUPPORT_COOLDOWN_TICKS = 100L;
    private static final double OWNER_SUPPORT_RANGE = 10.0D;
    private static final int OWNER_LOW_FOOD_LEVEL = 8;
    private static final double OWNER_LOW_HEALTH = 8.0D;
    private static final int EMPTY_CHEST_FREE_SLOT_THRESHOLD = 20;
    private static final int ASSIGNABLE_CHEST_FREE_SLOT_THRESHOLD = 12;
    private static final double CHEST_CATEGORY_MATCH_BONUS = 10.0D;
    private static final double CHEST_EMPTY_ASSIGN_BONUS = 8.0D;
    private static final double CHEST_CATEGORY_CONFLICT_PENALTY = 9.0D;
    private static final double CHEST_FRESHNESS_MULTIPLIER = 0.25D;
    private static final long GATHER_INTEGRATION_INTERVAL = 20L;
    private static final long GATHER_DASHBOARD_INTERVAL = 200L;
    private static final long GATHER_EVENT_INTERVAL = 100L;
    private static final long GATHER_HEALTH_INTERVAL = 200L;
    private static final String NBT_KEY_GATHER_SYSTEMS = "GatherSystems";
    private static final long GATHER_REPORT_COOLDOWN_TICKS = 40L;

    private static final int LOCAL_GATHER_FRONTIER_LIMIT = 10;
    private static final long LOCAL_BLOCKED_CANDIDATE_COOLDOWN_TICKS = 80L;
    private static final double LOCAL_BLOCKED_REQUEUE_DISTANCE_SQ = 4.0D;
    private static final double LOCAL_REPOSITION_RANGE = 4.5D;
    private static final double LOCAL_REPOSITION_OFFSET = 1.4D;
    private static final long LOCAL_REPOSITION_COOLDOWN_TICKS = 10L;
    private static final long LOCAL_REPOSITION_STALL_TICKS = 20L;
    private static final long LOCAL_VERTICAL_RETRY_STYLE_COOLDOWN_TICKS = 40L;

    private final InventoryController inventoryController;
    private final GatherSubsystemIntegrator gatherSubIntegrator = new GatherSubsystemIntegrator();
    private FarmingTaskController farmingTaskController;
    private AnimalTaskController animalTaskController;
    private TradeTaskController tradeTaskController;
    private UtilityTaskController utilityTaskController;
    private GatherTask currentTask;
    private BlockPos currentTarget;
    private boolean currentTargetFromLocalFrontier;
    private final Queue<BlockPos> localFrontier = new ArrayDeque<>();
    private final List<BlockPos> reopenedLocalCandidates = new ArrayList<>();
    private final List<BlockedGatherCandidate> blockedLocalCandidates = new ArrayList<>();
    private BlockPos lastVerifiedGatherOrigin;
    private BlockPos currentSearchAnchor;
    private BlockPos lastSearchProgressPos;
    private long lastSearchProgressTick;
    private long lastLocalRepositionTick;
    private VerticalRetryStyle activeVerticalRetryStyle = VerticalRetryStyle.NONE;
    private VerticalRetryEdgeSide activeVerticalRetryEdgeSide = VerticalRetryEdgeSide.NONE;
    private Direction activeHorizontalFaceDirection;
    private VerticalRetryFailureCause cooledVerticalRetryFailureCause = VerticalRetryFailureCause.NONE;
    private VerticalRetryEdgeSide cooledVerticalRetryEdgeSide = VerticalRetryEdgeSide.NONE;
    private VerticalRetryStyle cooledVerticalRetryStyle = VerticalRetryStyle.NONE;
    private VerticalRetryEdgeSide lastVerifiedHarvestEdgeSide = VerticalRetryEdgeSide.NONE;
    private int lastVerifiedHarvestEdgeFailureCount;
    private BlockPos lastObservedHorizontalFaceTarget;
    private int lastObservedHorizontalFaceCount;
    private int lastObservedHorizontalFaceMask;
    private Direction recentHorizontalFaceDirection;
    private long recentHorizontalFaceReopenTick;
    private Direction recentVerifiedSameFaceHarvestDirection;
    private int recentVerifiedSameFaceHarvestDepth;
    private int recentVerifiedSameFaceHarvestStreak;
    private int recentVerifiedSameFaceMaterialGain;
    private long recentVerifiedSameFaceHarvestTick;
    private int lastVerifiedRequestedCarryCount;
    private int lastVerifiedGatherCarryCount;
    private BlockPos cooledHorizontalFaceTarget;
    private Direction cooledHorizontalFaceDirection;
    private long cooledHorizontalFaceTick;
    private BlockPos alternateHorizontalFaceFailureTarget;
    private Direction alternateHorizontalFaceFailureDirection;
    private int alternateHorizontalFaceFailureCount;
    private long alternateHorizontalFaceFailureTick;
    private BlockPos recentHeightBandContinuityTarget;
    private Direction recentHeightBandContinuityDirection;
    private VerticalRetryEdgeSide recentHeightBandContinuityEdgeSide = VerticalRetryEdgeSide.NONE;
    private int recentHeightBandContinuityStreak;
    private long recentHeightBandContinuityTick;
    private long lastVerifiedHarvestEdgeTick;
    private long cooledVerticalRetryStyleTick;
    private int harvestCooldown;
    private int missedSearchTicks;
    private long lastPickupTick = Long.MIN_VALUE;
    private long lastOrganizeTick = Long.MIN_VALUE;
    private int organizePauseTicks;
    private int totalItemsCollected;
    private int containerStoreCount;
    private int containerRetrieveCount;
    private long nextGiveRetryTick;
    private int giveRetryCount;
    private long lastOwnerSupportTick = Long.MIN_VALUE;
    private String lastOwnerSupportTarget = "";
    private StorageDecision lastStorageDecision = StorageDecision.KEEP;
    private String lastStorageCategory = "";
    private String lastStorageReason = "";
    private BlockPos lastStoragePos;
    private long lastStorageTick = Long.MIN_VALUE;
    private boolean gatherPaused;
    private String gatherPauseReason = "";
    private final Map<String, Integer> gatheredItemCounts = new LinkedHashMap<>();
    private final Map<Long, ChestMemory> chestMemories = new LinkedHashMap<>();

    // Progressive mining state (CRITICAL 1)
    private BlockPos miningTargetPos;
    private float miningProgress;
    private String miningQuery = "";
    private long lastIntegrationTick = Long.MIN_VALUE;
    private long lastDashboardTick = Long.MIN_VALUE;
    private long lastEventTick = Long.MIN_VALUE;
    private long lastHealthTick = Long.MIN_VALUE;
    private String lastIntegratedReport = "";
    private String lastIntegratedEvent = "";
    private String lastIntegratedEmotion = "gather:emotion=calm";
    private String lastSystemHealthStatus = "gather:systems:health=stable";
    private String lastPriorityStatus = "gather:priority:focus=gather";
    private String lastSkillLibraryStatus = "memory:skill_library:count=0";
    private String lastCurriculumStatus = "memory:curriculum:focus=bootstrap_gather:queue=1";
    private String lastCodegenStatus = "memory:codegen:count=0";
    private String lastVerificationStatus = "verification:idle";
    private String lastCrossDomainStatus = "gather:crossdomain:idle";
    private String lastAdaptationStatus = "gather:adaptation:idle";
    private long lastSpokenGatherTick = Long.MIN_VALUE;
    private boolean gatherStartLogged;
    private final Map<String, Integer> crossSystemErrorCounts = new LinkedHashMap<>();
    private Map<String, Object> cachedResourceDashboard = Map.of();
    private final GatherLearningOrchestrator gatherLearningOrchestrator = new GatherLearningOrchestrator();
    private final AutoRestockController autoRestockController = new AutoRestockController();
    private final MiningVeinFollower miningVeinFollower = new MiningVeinFollower();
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
    private String lastMiningVeinStatus = "gather:mining:vein:connected=0:steps=0:pass=false";
    private String lastMiningDepthStatus = "gather:mining:depth:resource=coal:target_y=96:nether=false";
    private String lastMiningTorchStatus = "gather:mining:torch:interval=10:required=0:stock=0:shortage=0";
    private String lastMiningSafetyStatus = "gather:mining:safety:level=low:lava=false:gravel=false:water=false:hazards=0";
    private String lastMiningToolStatus = "gather:mining:tool:item=none:remaining=0:replace=true:reserve=0";
    private String lastMiningOreStatus = "gather:mining:ore:matches=0:exposed=0:nearest=-:query=none";
    private String lastMiningStripMineStatus = "gather:mining:strip:resource=coal:spacing=3:lanes=1:heading=steady";
    private String lastMiningBranchStatus = "gather:mining:branch:resource=coal:spacing=4:length=4:count=1:mode=survey";
    private String lastMiningCaveStatus = "gather:mining:cave:mode=tunnel:biome=overworld:checkpoints=1:exposed=0";
    private String lastMiningReturnStatus = "gather:mining:return:anchor=-:steps=0:urgent=false";
    private String lastMiningInventoryStatus = "gather:mining:inventory:free=0:junk=0:rare=0:action=keep_mining";
    private String lastMiningLavaStatus = "gather:mining:lava:detected=false:nether=false:action=clear";
    private String lastMiningGravelStatus = "gather:mining:gravel:detected=false:shovel=false:support=false:action=clear";
    private String lastMiningWaterStatus = "gather:mining:water:detected=false:bucket=false:blocks=false:action=clear";
    private String lastMiningXpStatus = "gather:mining:xp:orbs=0:bottles=0:owner_level=0:action=idle";
    private String lastMiningEfficiencyStatus = "gather:mining:efficiency:score=0:grade=low:replace=false:inventory=false";
    private String lastMiningFortuneStatus = "gather:mining:fortune:resource=coal:prefer=false:yield=low";
    private String lastMiningSilkTouchStatus = "gather:mining:silk_touch:resource=coal:prefer=false:reason=direct_yield";
    private String lastMiningResourceEstimateStatus = "gather:mining:estimate:resource=coal:reserve=0:band=low";
    private String lastMiningDangerZoneStatus = "gather:mining:danger:zones=0:level=low:cave=false";
    private String lastMiningChunkStatus = "gather:mining:chunk:matches=0:chunks=0:query=none";
    private String lastMiningProgressStatus = "gather:mining:progress:resource=coal:percent=0:pace=approaching:danger=low";
    private String lastMiningAutoSmeltStatus = "gather:mining:smelt:resource=coal:raw=0:fuel=0:action=skip";
    private String lastMiningNetheriteStatus = "gather:mining:netherite:active=false:target_y=15:mode=standby:danger=low";
    private String lastMiningDiamondStatus = "gather:mining:diamond:active=false:target_y=-59:mode=standby:cave=false";
    private final Map<String, String> advancedMiningStatuses = new LinkedHashMap<>();
    private final Map<String, String> advancedGatherStatuses = new LinkedHashMap<>();

    public GatherController(InventoryController inventoryController) {
        this.inventoryController = inventoryController;
    }

    public void setFarmingTaskController(FarmingTaskController farmingTaskController) {
        this.farmingTaskController = farmingTaskController;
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
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        if (!this.gatherStartLogged
            && companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.GATHER_RESOURCE
            && !companion.getBehaviorSettings().getRequestedResource().isBlank()) {
            AiCompanionMod.LOGGER.info("GATHER STARTED: resource={}, target={}",
                companion.getBehaviorSettings().getRequestedResource(), this.currentTarget);
            this.gatherStartLogged = true;
        }
        if (this.gatherStartLogged
            && (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.GATHER_RESOURCE
                || companion.getBehaviorSettings().getRequestedResource().isBlank())) {
            this.gatherStartLogged = false;
        }
        long currentTick = Math.max(0L, companion.getWorld().getTime());
        try {
            this.gatherSubIntegrator.tick(companion, currentTick);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[GatherController] Swallowed exception", e);
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null || companion.isInFirstContactSequence() || companion.getTarget() != null) {
            return;
        }
        tickGatherIntegration(companion);

        if (this.harvestCooldown > 0) {
            this.harvestCooldown--;
        }
        // Progressive mining tick (CRITICAL 1)
        if (tickProgressiveMining(companion)) {
            return;
        }
        if (this.organizePauseTicks > 0) {
            this.organizePauseTicks--;
            companion.getNavigation().stop();
            companion.getBehaviorSettings().setLastWorkCycleSummary(firstNonBlank(this.lastIntegratedReport, "gather:organizing"));
            return;
        }

        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.GATHER_RESOURCE
            || companion.getBehaviorSettings().getRequestedResource().isBlank()) {
            cancelProgressiveMining(companion);
            this.currentTask = null;
            this.currentTarget = null;
            this.currentTargetFromLocalFrontier = false;
            clearSearchState();
            this.missedSearchTicks = 0;
            if (maybeOrganizeInventory(companion)) {
                return;
            }
            runBackgroundStorage(companion, owner);
            tryPickupNearbyDrops(companion, "", 0);
            collectNearbyExperienceOrbs(companion);
            if (!this.lastIntegratedReport.isBlank()) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(this.lastIntegratedReport);
            }
            return;
        }

        String query = normalizeResourceQuery(companion.getBehaviorSettings().getRequestedResource());
        int requestedAmount = resolveRequestedAmount(companion.getBehaviorSettings().getRequestedResourceAmount());
        this.currentTask = new GatherTask(query, 10);
        if (syncVerifiedGatherCarryState(query)) {
            refreshQueuedPostGatherStorage(companion, owner);
        }
        if (maybeOrganizeInventory(companion)) {
            return;
        }
        if (consumeFoodIfNeeded(companion)) {
            return;
        }
        if (maybeSupportOwner(companion, owner)) {
            return;
        }
        if (this.gatherPaused) {
            if (canResumeGather(companion, owner)) {
                resumeGather(companion);
            } else {
                maintainPausedGather(companion, owner);
                return;
            }
        } else if (shouldPauseGather(companion, owner)) {
            pauseGather(companion, pauseReason(companion, owner));
            maintainPausedGather(companion, owner);
            return;
        }

        if (shouldCompleteGather(this.inventoryController.countMatchingTarget(query), requestedAmount)) {
            completeTask(companion, query, requestedAmount);
            return;
        }

        if (tryPickupNearbyDrops(companion, query, requestedAmount)) {
            if (shouldCompleteGather(this.inventoryController.countMatchingTarget(query), requestedAmount)) {
                completeTask(companion, query, requestedAmount);
            }
            return;
        }
        collectNearbyExperienceOrbs(companion);
        if (isDropPickupQuery(query)) {
            reportOwner(companion, "gather.no_drops", "주울 게 없어.");
            companion.getBehaviorSettings().setRequestedResource("");
            companion.getBehaviorSettings().setRequestedResourceAmount(0);
            companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.OBSERVE_WORLD);
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:no_drops");
            return;
        }

        if (this.inventoryController.shouldPreserveRareMaterialBudgetFor(query) && this.inventoryController.estimatedFreeCapacity() <= 1) {
            abandonTask(companion, "Paused gathering " + query + " because carried storage was full of rarer items");
            return;
        }

        ensureRequiredToolEquipped(companion, query);
        if (this.currentTarget == null || companion.getWorld().getBlockState(this.currentTarget).isAir()) {
            this.currentTarget = null;
            this.currentTargetFromLocalFrontier = false;
            if (!acquireGatherTarget(companion, query, requestedAmount)) {
                return;
            }
        }

        if (this.currentTarget == null) {
            return;
        }

        trackRecentHorizontalFaceReopen(companion);
        trackRecentHeightBandContinuity(companion);
        if (companion.squaredDistanceTo(this.currentTarget.getX() + 0.5D, this.currentTarget.getY(), this.currentTarget.getZ() + 0.5D) > 6.25D) {
            long stalledTicks = searchStalledTicks(companion);
            Vec3d localReposition = this.currentTargetFromLocalFrontier
                ? chooseLocalFrontierRepositionPoint(companion, this.currentTarget)
                : null;
            if (this.currentTargetFromLocalFrontier
                && shouldAttemptLocalFrontierReposition(
                    companion.squaredDistanceTo(this.currentTarget.getX() + 0.5D, this.currentTarget.getY(), this.currentTarget.getZ() + 0.5D),
                    stalledTicks,
                    companion.getWorld().getTime() - this.lastLocalRepositionTick,
                    localReposition != null
                )) {
                companion.getNavigation().startMovingTo(localReposition.x, localReposition.y, localReposition.z, 1.05D);
                this.activeVerticalRetryStyle = classifyVerticalRetryStyle(
                    companion.getBlockY(),
                    this.currentTarget.getY(),
                    BlockPos.ofFloored(localReposition).getY()
                );
                this.activeVerticalRetryEdgeSide = classifyVerticalRetryEdgeSide(
                    companion.getBlockY(),
                    this.currentTarget.getY(),
                    BlockPos.ofFloored(localReposition).getY()
                );
                this.activeHorizontalFaceDirection = classifyHorizontalFaceDirection(this.currentTarget, BlockPos.ofFloored(localReposition));
                companion.getBehaviorSettings().setLastWorkCycleSummary("gather:frontier-reposition");
                this.lastLocalRepositionTick = companion.getWorld().getTime();
                trackSearchProgress(companion);
                return;
            }
            if (shouldRetargetAfterSearchStall(stalledTicks, companion.getNavigation().isIdle())) {
                if (this.currentTargetFromLocalFrontier) {
                    BlockPos blockedTarget = this.currentTarget == null ? null : this.currentTarget.toImmutable();
                    rememberFailedVerticalRetryStyle(companion, companion.getNavigation().isIdle());
                    rememberBlockedLocalCandidate(companion, blockedTarget);
                    this.currentTarget = null;
                    this.currentTargetFromLocalFrontier = false;
                    resetSearchProgressTracker(companion);
                    companion.getBehaviorSettings().setLastWorkCycleSummary("gather:frontier-retarget");
                    AiCompanionMod.LOGGER.info("Gather recovery: cooling blocked local candidate query={} target={}", query, formatPos(blockedTarget));
                    return;
                }
                this.currentTarget = null;
                this.currentTargetFromLocalFrontier = false;
                this.activeVerticalRetryStyle = VerticalRetryStyle.NONE;
                this.activeVerticalRetryEdgeSide = VerticalRetryEdgeSide.NONE;
                this.activeHorizontalFaceDirection = null;
                resetSearchProgressTracker(companion);
                companion.getBehaviorSettings().setLastWorkCycleSummary("gather:retarget");
                AiCompanionMod.LOGGER.info("Gather recovery: retargeting stalled gather target query={} anchor={}", query, formatPos(this.currentSearchAnchor));
                return;
            }
                navigateToCachedOrDirect(companion, this.currentTarget, 1.0D, "gather_target");
            trackSearchProgress(companion);
            return;
        }

        if (this.harvestCooldown == 0) {
            harvest(companion, this.currentTarget, query);
            this.currentTarget = null;
            this.currentTargetFromLocalFrontier = false;
            this.activeVerticalRetryStyle = VerticalRetryStyle.NONE;
            this.activeVerticalRetryEdgeSide = VerticalRetryEdgeSide.NONE;
            this.activeHorizontalFaceDirection = null;
            this.harvestCooldown = 12;
            this.missedSearchTicks = 0;
        }
    }

    private void runBackgroundStorage(CompanionEntity companion, ServerPlayerEntity owner) {
        StorageDecision storageDecision = resolveBackgroundStorageDecision(companion, owner);
        if (storageDecision == StorageDecision.DELIVER_TO_OWNER && !this.inventoryController.isEmpty()) {
            giveToPlayer(companion, owner, "", 0);
        } else if (storageDecision == StorageDecision.STORE_IN_NEARBY_CONTAINER && !this.inventoryController.isEmpty()) {
            storeNearby(companion);
        }
    }

    private void completeTask(CompanionEntity companion, String query, int requestedAmount) {
        int collected = this.inventoryController.countMatchingTarget(query);
        String summary = "Collected " + collected + " " + query + " after requesting " + requestedAmount + " | " + getGatherStats();
        companion.getBehaviorSettings().setRequestedResource("");
        companion.getBehaviorSettings().setRequestedResourceAmount(0);
        this.currentTask = null;
        this.currentTarget = null;
        this.currentTargetFromLocalFrontier = false;
        clearSearchState();
        this.missedSearchTicks = 0;
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            summary,
            3,
            companion.getWorld().getTime(),
            companion.getBlockPos()
        );
        companion.getMemorySystem().recordActionOutcome(
            "gather_resource",
            true,
            companion.getWorld().getTime(),
            companion.getBlockPos(),
            summary
        );
        companion.getMemorySystem().recordActionOutcome(
            "gather_" + query,
            true,
            companion.getWorld().getTime(),
            companion.getBlockPos(),
            "Verified gathered count for " + query + ": " + collected
        );
        companion.getMemorySystem().recordStrategyValue(
            "gather.preference." + query,
            0.20D,
            companion.getWorld().getTime(),
            companion.getBlockPos(),
            "Gather preference learned for " + query + " after successful collection"
        );
        companion.getMemorySystem().registerLearnedSkill(
            currentGatherSkillName(query),
            "gather",
            currentGatherSkillDescriptionCode(query),
            "gather",
            companion.getWorld().getTime(),
            new java.util.LinkedHashSet<>(List.of(query, primaryCarriedCategory()))
        );
        companion.getMemorySystem().recordSkillExecution(
            currentGatherSkillName(query),
            "gather",
            true,
            companion.getWorld().getTime(),
            "gather:complete",
            companion.getBlockPos()
        );
        companion.getMemorySystem().recordSkillValidation(
            currentGatherSkillName(query),
            true,
            "gather:validation:complete",
            companion.getWorld().getTime(),
            companion.getBlockPos()
        );
        companion.getMemorySystem().storeGeneratedSkillDraft(
            currentGatherSkillName(query),
            "gather",
            currentGatherGeneratedCode(query),
            companion.getWorld().getTime()
        );
        companion.getMemorySystem().promoteGeneratedSkillDraft(currentGatherSkillName(query), companion.getWorld().getTime());
        refreshV6LearningStatus(companion, query);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
            true,
            summary,
            gatherOutcomeKind(true, summary),
            companion.getWorld().getTime()
        );
        if (!queuePostGatherStorage(companion)) {
            companion.getBehaviorSettings().setCurrentDirective(
                companion.getBehaviorSettings().resolvePostTaskDirective(companion.getPerceptionSnapshot().isOwnerFarAway())
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:complete");
        }
        AiCompanionMod.LOGGER.info("Gather result: completed query={} collected={} requested={}", query, collected, requestedAmount);
    }

    private boolean queuePostGatherStorage(CompanionEntity companion) {
        Optional<String> existingQueuedAction = queuedPostGatherStorageAction(companion);
        if (existingQueuedAction.isPresent()) {
            companion.getBehaviorSettings().setCurrentDirective(
                companion.getBehaviorSettings().getAutonomy() == AutonomyLevel.CLOSE_SUPPORT
                    ? CompanionDirective.FOLLOW_PLAYER
                    : CompanionDirective.OBSERVE_WORLD
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:queued-" + existingQueuedAction.get().toLowerCase(Locale.ROOT));
            return true;
        }

        ServerPlayerEntity owner = companion.getOwnerPlayer();
        StorageDecision storageDecision = resolvePostGatherStorageDecision(companion, owner, this.inventoryController.isEmpty());
        Optional<CompanionTask> followUpTask = createManagedPostGatherFollowUpTask(
            storageDecision,
            this.inventoryController.isEmpty(),
            false,
            companion.getWorld().getTime(),
            "gather-followup"
        );
        if (followUpTask.isEmpty()) {
            return false;
        }
        companion.getTaskQueue().enqueue(followUpTask.get());
        companion.getBehaviorSettings().setCurrentDirective(
            companion.getBehaviorSettings().getAutonomy() == AutonomyLevel.CLOSE_SUPPORT
                ? CompanionDirective.FOLLOW_PLAYER
                : CompanionDirective.OBSERVE_WORLD
        );
        companion.getBehaviorSettings().setLastWorkCycleSummary("gather:queued-" + followUpTask.get().actionId().toLowerCase(Locale.ROOT));
        return true;
    }

    private Optional<String> queuedPostGatherStorageAction(CompanionEntity companion) {
        return companion.getTaskQueue().snapshot().stream()
            .skip(1)
            .map(CompanionTask::actionId)
            .filter(GatherController::isPostGatherStorageAction)
            .findFirst();
    }


    private void refreshQueuedPostGatherStorage(CompanionEntity companion, ServerPlayerEntity owner) {
        List<CompanionTask> followers = companion.getTaskQueue().snapshot().stream().skip(1).toList();
        if (followers.stream().noneMatch(GatherController::isGatherManagedPostGatherStorageFollower)) {
            return;
        }

        boolean inventoryEmpty = this.inventoryController.isEmpty();
        StorageDecision storageDecision = resolvePostGatherStorageDecision(companion, owner, inventoryEmpty);
        List<CompanionTask> refreshed = refreshedManagedPostGatherFollowers(
            followers,
            storageDecision,
            inventoryEmpty,
            companion.getWorld().getTime()
        );
        if (!sameFollowerChain(followers, refreshed)) {
            companion.getTaskQueue().replaceFollowers(refreshed, companion.getWorld().getTime(), "refresh-gather-followup");
        }
    }

    private static boolean sameFollowerChain(List<CompanionTask> current, List<CompanionTask> refreshed) {
        if (current.size() != refreshed.size()) {
            return false;
        }
        for (int i = 0; i < current.size(); i++) {
            CompanionTask left = current.get(i);
            CompanionTask right = refreshed.get(i);
            if (!left.actionId().equals(right.actionId()) || !left.source().equals(right.source())) {
                return false;
            }
        }
        return true;
    }

    static String postGatherFollowUpActionForTest(StorageDecision decision, boolean inventoryEmpty) {
        return postGatherFollowUpAction(decision, inventoryEmpty);
    }

    static List<String> gatherExploreResumeChainActionsForTest(String query, int requestedAmount, StorageDecision decision, boolean inventoryEmpty) {
        return buildGatherExplorationChain(query, requestedAmount, decision, inventoryEmpty, 0L).stream()
            .map(CompanionTask::actionId)
            .toList();
    }


    public static List<CompanionTask> refreshPendingPostGatherFollowersForCarryOver(
        List<CompanionTask> followers,
        StorageDecision decision,
        boolean inventoryEmpty,
        long gameTime
    ) {
        return refreshedPostGatherFollowers(followers, decision, inventoryEmpty, gameTime);
    }

    static List<String> refreshedPendingPostGatherFollowerSpecsForTest(List<String> followerSpecs, StorageDecision decision, boolean inventoryEmpty) {
        return refreshPendingPostGatherFollowersForCarryOver(
            followerSpecs.stream()
                .map(spec -> {
                    String[] parts = spec.split("@", 2);
                    String actionId = parts[0];
                    String source = parts.length > 1 ? parts[1] : "test";
                    return new CompanionTask(actionId, "test", source, new JsonObject(), 0L, "");
                })
                .toList(),
            decision,
            inventoryEmpty,
            0L
        ).stream().map(task -> task.actionId() + "@" + task.source()).toList();
    }

    private static String postGatherFollowUpAction(StorageDecision decision, boolean inventoryEmpty) {
        if (inventoryEmpty || decision == null) {
            return "";
        }
        return switch (decision) {
            case DELIVER_TO_OWNER -> "DELIVER_ITEMS_TO_PLAYER";
            case STORE_IN_NEARBY_CONTAINER -> "STORE_ITEMS_IN_CONTAINER";
            case KEEP -> "";
        };
    }

    private static Optional<CompanionTask> buildPostGatherFollowUpTask(
        StorageDecision decision,
        boolean inventoryEmpty,
        boolean allowCarryOverWhenEmpty,
        long gameTime,
        String source
    ) {
        String actionId = allowCarryOverWhenEmpty && inventoryEmpty
            ? postGatherFollowUpAction(decision, false)
            : postGatherFollowUpAction(decision, inventoryEmpty);
        if (actionId.isBlank()) {
            return Optional.empty();
        }
        JsonObject params = new JsonObject();
        params.addProperty("scope", "carried");
        return Optional.of(new CompanionTask(
            actionId,
            "inventory_storage",
            source,
            params,
            gameTime,
            "verified post-gather storage follow-up"
        ));
    }

    private Optional<CompanionTask> createManagedPostGatherFollowUpTask(
        StorageDecision decision,
        boolean inventoryEmpty,
        boolean allowCarryOverWhenEmpty,
        long gameTime,
        String source
    ) {
        String actionId = allowCarryOverWhenEmpty && inventoryEmpty
            ? postGatherFollowUpAction(decision, false)
            : postGatherFollowUpAction(decision, inventoryEmpty);
        if (actionId.isBlank()) {
            return Optional.empty();
        }
        JsonObject params = new JsonObject();
        params.addProperty("scope", "carried");
        params.addProperty("storage_category", this.lastStorageCategory.isBlank() ? preferredChestCategoryForCarriedItems() : this.lastStorageCategory);
        params.addProperty("storage_reason", this.lastStorageReason.isBlank() ? "post_gather_followup" : this.lastStorageReason);
        params.addProperty("storage_target", formatPos(this.lastStoragePos));
        return Optional.of(new CompanionTask(
            actionId,
            "inventory_storage",
            source,
            params,
            gameTime,
            "verified post-gather storage follow-up"
        ));
    }

    private static boolean isPostGatherStorageAction(String actionId) {
        return "DELIVER_ITEMS_TO_PLAYER".equals(actionId) || "STORE_ITEMS_IN_CONTAINER".equals(actionId);
    }

    private static boolean isGatherManagedPostGatherStorageFollower(CompanionTask task) {
        return isPostGatherStorageAction(task.actionId())
            && ("gather-followup".equals(task.source()) || "gather-followup-pending".equals(task.source()));
    }

    private static List<CompanionTask> refreshedPostGatherFollowers(
        List<CompanionTask> followers,
        StorageDecision storageDecision,
        boolean inventoryEmpty,
        long gameTime
    ) {
        List<CompanionTask> refreshed = new ArrayList<>();
        boolean hasExternalStorageFollowUp = false;
        for (CompanionTask task : followers) {
            if (isGatherManagedPostGatherStorageFollower(task)) {
                continue;
            }
            refreshed.add(task);
            if (isPostGatherStorageAction(task.actionId())) {
                hasExternalStorageFollowUp = true;
            }
        }
        if (!hasExternalStorageFollowUp) {
            buildPostGatherFollowUpTask(
                storageDecision,
                inventoryEmpty,
                true,
                gameTime,
                inventoryEmpty ? "gather-followup-pending" : "gather-followup"
            ).ifPresent(refreshed::add);
        }
        return List.copyOf(refreshed);
    }

    private List<CompanionTask> refreshedManagedPostGatherFollowers(
        List<CompanionTask> followers,
        StorageDecision storageDecision,
        boolean inventoryEmpty,
        long gameTime
    ) {
        List<CompanionTask> refreshed = new ArrayList<>();
        boolean hasExternalStorageFollowUp = false;
        for (CompanionTask task : followers) {
            if (isGatherManagedPostGatherStorageFollower(task)) {
                continue;
            }
            refreshed.add(task);
            if (isPostGatherStorageAction(task.actionId())) {
                hasExternalStorageFollowUp = true;
            }
        }
        if (!hasExternalStorageFollowUp) {
            boolean pendingCarryOver = inventoryEmpty && storageDecision != StorageDecision.KEEP;
            createManagedPostGatherFollowUpTask(
                storageDecision,
                inventoryEmpty,
                pendingCarryOver,
                gameTime,
                pendingCarryOver ? "gather-followup-pending" : "gather-followup"
            ).ifPresent(refreshed::add);
        }
        return List.copyOf(refreshed);
    }

    private static List<CompanionTask> buildGatherExplorationChain(
        String query,
        int requestedAmount,
        StorageDecision storageDecision,
        boolean inventoryEmpty,
        long gameTime
    ) {
        String searchTarget = explorationSearchTargetForQuery(query);
        if (searchTarget.isBlank()) {
            return List.of();
        }

        List<CompanionTask> tasks = new ArrayList<>();

        JsonObject exploreParams = new JsonObject();
        exploreParams.addProperty("search_target", searchTarget);
        tasks.add(new CompanionTask(
            "EXPLORE_AREA",
            "exploration_navigation",
            "gather-escalation",
            exploreParams,
            gameTime,
            "Escalated gather after exhausting nearby anchors for " + query
        ));

        JsonObject gatherParams = new JsonObject();
        gatherParams.addProperty("resource_type", query);
        gatherParams.addProperty("item_count", requestedAmount);
        tasks.add(new CompanionTask(
            "GATHER_RESOURCE",
            "gathering_resources",
            "gather-resume",
            gatherParams,
            gameTime,
            "Resume verified gather after exploration lead for " + query
        ));

        boolean pendingCarryOver = inventoryEmpty && storageDecision != StorageDecision.KEEP;
        buildPostGatherFollowUpTask(
            storageDecision,
            inventoryEmpty,
            pendingCarryOver,
            gameTime,
            pendingCarryOver ? "gather-followup-pending" : "gather-followup"
        ).ifPresent(tasks::add);
        return List.copyOf(tasks);
    }

    private List<CompanionTask> buildResolvedGatherExplorationChain(
        String query,
        int requestedAmount,
        StorageDecision storageDecision,
        boolean inventoryEmpty,
        long gameTime
    ) {
        String searchTarget = explorationSearchTargetForQuery(query);
        if (searchTarget.isBlank()) {
            return List.of();
        }

        List<CompanionTask> tasks = new ArrayList<>();

        JsonObject exploreParams = new JsonObject();
        exploreParams.addProperty("search_target", searchTarget);
        tasks.add(new CompanionTask(
            "EXPLORE_AREA",
            "exploration_navigation",
            "gather-escalation",
            exploreParams,
            gameTime,
            "Escalated gather after exhausting nearby anchors for " + query
        ));

        JsonObject gatherParams = new JsonObject();
        gatherParams.addProperty("resource_type", query);
        gatherParams.addProperty("item_count", requestedAmount);
        tasks.add(new CompanionTask(
            "GATHER_RESOURCE",
            "gathering_resources",
            "gather-resume",
            gatherParams,
            gameTime,
            "Resume verified gather after exploration lead for " + query
        ));

        boolean pendingCarryOver = inventoryEmpty && storageDecision != StorageDecision.KEEP;
        createManagedPostGatherFollowUpTask(
            storageDecision,
            inventoryEmpty,
            pendingCarryOver,
            gameTime,
            pendingCarryOver ? "gather-followup-pending" : "gather-followup"
        ).ifPresent(tasks::add);
        return List.copyOf(tasks);
    }

    private boolean acquireGatherTarget(CompanionEntity companion, String query, int requestedAmount) {
        List<BlockPos> scannedTargets = scanResources(companion, companion.getBlockPos(), RESOURCE_SCAN_RADIUS, query);
        if (scannedTargets.isEmpty() && companion.getOwnerPlayer() != null) {
            scannedTargets = scanResources(companion, companion.getOwnerPlayer().getBlockPos(), RESOURCE_SCAN_RADIUS, query);
        }
        if (!scannedTargets.isEmpty()) {
            this.currentTarget = scannedTargets.getFirst().toImmutable();
            this.currentTargetFromLocalFrontier = false;
            this.missedSearchTicks = 0;
            resetSearchProgressTracker(companion);
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:scan-target");
            AiCompanionMod.LOGGER.info("Gather dispatch: query={} scanned-target={}", query, formatPos(this.currentTarget));
            return true;
        }

        Optional<BlockPos> frontierTarget = pollLocalFrontierTarget(companion, this.currentTask);
        if (frontierTarget.isPresent()) {
            this.currentTarget = frontierTarget.get().toImmutable();
            this.currentTargetFromLocalFrontier = true;
            this.missedSearchTicks = 0;
            resetSearchProgressTracker(companion);
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:frontier-target");
            AiCompanionMod.LOGGER.info("Gather dispatch: query={} frontier-target={}", query, formatPos(this.currentTarget));
            return true;
        }

        List<BlockPos> anchors = gatherSearchAnchors(companion, query, this.currentTask == null ? 10 : this.currentTask.searchRadius());
        if (anchors.isEmpty()) {
            this.missedSearchTicks++;
            if (shouldHandOffGatherToExploration(query, this.missedSearchTicks)
                && handOffGatherToExploration(companion, query, requestedAmount, "no-nearby-anchor")) {
                return false;
            }
            if (this.missedSearchTicks >= 40) {
                abandonTask(companion, "No matching gather target remained nearby before collecting " + requestedAmount + " " + query);
            }
            return false;
        }
        if (this.currentSearchAnchor == null || anchors.stream().noneMatch(this.currentSearchAnchor::equals)) {
            this.currentSearchAnchor = anchors.getFirst().toImmutable();
            resetSearchProgressTracker(companion);
        }

        int anchorAttempts = anchors.size();
        for (int i = 0; i < anchorAttempts; i++) {
            if (shouldApproachSearchAnchor(companion, this.currentSearchAnchor)) {
                if (shouldRetargetAfterSearchStall(searchStalledTicks(companion), companion.getNavigation().isIdle())) {
                    rotateToNextSearchAnchor(anchors, companion);
                    continue;
                }
                navigateToCachedOrDirect(companion, this.currentSearchAnchor, 1.0D, "gather_anchor");
                companion.getBehaviorSettings().setLastWorkCycleSummary("gather:search-anchor");
                trackSearchProgress(companion);
                return false;
            }
            Optional<BlockPos> anchoredTarget = findTargetBlockNearAnchor(companion, this.currentTask, this.currentSearchAnchor);
            if (anchoredTarget.isPresent()) {
                this.currentTarget = anchoredTarget.get().toImmutable();
                this.currentTargetFromLocalFrontier = false;
                this.missedSearchTicks = 0;
                resetSearchProgressTracker(companion);
                companion.getBehaviorSettings().setLastWorkCycleSummary("gather:target-acquired");
                AiCompanionMod.LOGGER.info(
                    "Gather dispatch: query={}, amount={}, anchor={}, target={}",
                    query,
                    requestedAmount,
                    formatPos(this.currentSearchAnchor),
                    formatPos(this.currentTarget)
                );
                return true;
            }
            if (!rotateToNextSearchAnchor(anchors, companion)) {
                break;
            }
        }

        this.missedSearchTicks++;
        if (shouldHandOffGatherToExploration(query, this.missedSearchTicks)
            && handOffGatherToExploration(companion, query, requestedAmount, "anchor-exhausted")) {
            return false;
        }
        if (this.missedSearchTicks >= 40) {
            abandonTask(companion, "No matching gather target remained nearby before collecting " + requestedAmount + " " + query);
        }
        return false;
    }

    static String explorationSearchTargetForTest(String query) {
        return explorationSearchTargetForQuery(query);
    }

    static boolean shouldHandOffGatherToExplorationForTest(String query, int missedSearchTicks) {
        return shouldHandOffGatherToExploration(query, missedSearchTicks);
    }

    private static boolean shouldHandOffGatherToExploration(String query, int missedSearchTicks) {
        return missedSearchTicks >= GATHER_EXPLORE_HANDOFF_MISSED_TICKS && !explorationSearchTargetForQuery(query).isBlank();
    }

    private static String explorationSearchTargetForQuery(String query) {
        if (query == null || query.isBlank()) {
            return "";
        }
        return switch (query) {
            case "wood" -> "forest";
            case "coal", "stone", "dirt", "sand", "food", "utility" -> query;
            default -> "";
        };
    }

    private boolean handOffGatherToExploration(CompanionEntity companion, String query, int requestedAmount, String reason) {
        String searchTarget = explorationSearchTargetForQuery(query);
        if (searchTarget.isBlank()) {
            return false;
        }
        long gameTime = companion.getWorld().getTime();
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        StorageDecision storageDecision = resolvePostGatherStorageDecision(companion, owner, this.inventoryController.isEmpty());
        List<CompanionTask> handoffChain = buildResolvedGatherExplorationChain(
            query,
            requestedAmount,
            storageDecision,
            this.inventoryController.isEmpty(),
            gameTime
        );
        companion.getTaskQueue().replaceWith(handoffChain, gameTime, "gather-escalation");
        companion.getTaskQueue().markHeadActive(gameTime);
        companion.getBehaviorSettings().setRequestedExplorationTarget(searchTarget);
        companion.getBehaviorSettings().setRequestedLeadMode(false);
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.EXPLORE_AREA);
        companion.getBehaviorSettings().setLastWorkCycleSummary("gather:handoff-explore:" + searchTarget);
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            "Escalating gather for " + query + " into nearby exploration after exhausting local anchors",
            2,
            gameTime,
            companion.getBlockPos()
        );
        this.currentTask = null;
        this.currentTarget = null;
        this.currentTargetFromLocalFrontier = false;
        clearSearchState();
        this.missedSearchTicks = 0;
        AiCompanionMod.LOGGER.info(
            "Gather recovery: escalated query={} requested={} into exploration target={} reason={} chainSize={}",
            query,
            requestedAmount,
            searchTarget,
            reason,
            handoffChain.size()
        );
        return true;
    }

    private boolean rotateToNextSearchAnchor(List<BlockPos> anchors, CompanionEntity companion) {
        if (anchors.isEmpty()) {
            return false;
        }
        int currentIndex = this.currentSearchAnchor == null ? -1 : anchors.indexOf(this.currentSearchAnchor);
        int nextIndex = currentIndex + 1;
        if (nextIndex < 0 || nextIndex >= anchors.size()) {
            return false;
        }
        this.currentSearchAnchor = anchors.get(nextIndex).toImmutable();
        this.currentTarget = null;
        this.currentTargetFromLocalFrontier = false;
        resetSearchProgressTracker(companion);
        companion.getBehaviorSettings().setLastWorkCycleSummary("gather:search-retarget");
        return true;
    }

    private void abandonTask(CompanionEntity companion, String summary) {
        GatherTask abandonedTask = this.currentTask;
        String resourceQuery = abandonedTask == null ? "" : abandonedTask.resourceQuery();
        int requestedAmount = abandonedTask == null ? 0 : companion.getBehaviorSettings().getRequestedResourceAmount();
        int collected = resourceQuery.isBlank() ? 0 : this.inventoryController.countMatchingTarget(resourceQuery);
        String resolvedSummary = summarizePartialGatherFailure(resourceQuery, collected, requestedAmount, summary);
        companion.getBehaviorSettings().setRequestedResource("");
        companion.getBehaviorSettings().setRequestedResourceAmount(0);
        companion.getBehaviorSettings().setCurrentDirective(
            companion.getBehaviorSettings().getAutonomy() == AutonomyLevel.CLOSE_SUPPORT
                ? CompanionDirective.FOLLOW_PLAYER
                : CompanionDirective.OBSERVE_WORLD
        );
        this.currentTask = null;
        this.currentTarget = null;
        this.currentTargetFromLocalFrontier = false;
        clearSearchState();
        this.missedSearchTicks = 0;
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            resolvedSummary,
            2,
            companion.getWorld().getTime(),
            companion.getBlockPos()
        );
        companion.getMemorySystem().recordActionOutcome("gather_resource", false, companion.getWorld().getTime(), companion.getBlockPos(), resolvedSummary);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
            false,
            resolvedSummary,
            gatherOutcomeKind(false, resolvedSummary),
            companion.getWorld().getTime()
        );
        if (abandonedTask != null) {
            companion.getMemorySystem().recordActionOutcome(
                "gather_" + abandonedTask.resourceQuery(),
                false,
                companion.getWorld().getTime(),
                companion.getBlockPos(),
                "Verified gather failed for " + abandonedTask.resourceQuery() + ": " + resolvedSummary
            );
        }
        boolean queuedCleanup = collected > 0 && queuePostGatherStorage(companion);
        if (!queuedCleanup) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:failed");
        }
        companion.getMemorySystem().setActionCooldown("gather_resource", companion.getWorld().getTime() + 200L);
        if (abandonedTask != null) {
            companion.getMemorySystem().setActionCooldown("gather_" + abandonedTask.resourceQuery(), companion.getWorld().getTime() + 200L);
            companion.getMemorySystem().recordStrategyValue(
                "gather.preference." + abandonedTask.resourceQuery(),
                -0.10D,
                companion.getWorld().getTime(),
                companion.getBlockPos(),
                "Gather preference cooled for " + abandonedTask.resourceQuery() + " after failed collection"
            );
        }
        AiCompanionMod.LOGGER.info("Gather result: abandoned autonomous/active gather task collected={} reason={}", collected, resolvedSummary);
    }

    static String summarizePartialGatherFailure(String resourceQuery, int collected, int requestedAmount, String summary) {
        if (resourceQuery == null || resourceQuery.isBlank() || collected <= 0) {
            return summary;
        }
        int requested = resolveRequestedAmount(requestedAmount);
        return "Partially collected " + collected + " " + resourceQuery + " before stopping short of " + requested + ": " + summary;
    }

    private Optional<BlockPos> findTargetBlock(CompanionEntity companion, GatherTask task) {
        return gatherSearchAnchors(companion, task.resourceQuery(), task.searchRadius()).stream()
            .map(anchor -> findTargetBlockNearAnchor(companion, task, anchor))
            .flatMap(Optional::stream)
            .min(Comparator.comparingDouble(pos -> pos.getSquaredDistance(companion.getBlockPos())));
    }

    private Optional<BlockPos> pollLocalFrontierTarget(CompanionEntity companion, GatherTask task) {
        pruneBlockedLocalCandidates(companion);
        while (true) {
            while (!this.localFrontier.isEmpty()) {
                BlockPos candidate = this.localFrontier.poll();
                if (candidate == null || isBlockedLocalCandidate(candidate, companion.getWorld().getTime())) {
                    continue;
                }
                BlockState state = companion.getWorld().getBlockState(candidate);
                if (matchesResource(task.resourceQuery(), state) && canHarvest(companion, state)) {
                    return Optional.of(candidate.toImmutable());
                }
            }
            if (this.reopenedLocalCandidates.isEmpty()) {
                return Optional.empty();
            }
            mergeReopenedCandidatesIntoLocalFrontier(List.of());
        }
    }

    private void rememberVerifiedHarvestEdgeNeighborhood(CompanionEntity companion, BlockPos target) {
        this.lastVerifiedHarvestEdgeSide = classifyVerticalRetryEdgeSide(companion.getBlockY(), target.getY(), target.getY());
        this.lastVerifiedHarvestEdgeFailureCount = 0;
        this.lastVerifiedHarvestEdgeTick = companion.getWorld().getTime();
    }

    private void rememberBlockedLocalCandidate(CompanionEntity companion, BlockPos target) {
        if (target == null) {
            return;
        }
        burnRecentHorizontalFaceReopenFreshness(companion, target);
        rememberFailedHorizontalFaceDirection(companion, target);
        rememberFailedAlternateHorizontalFace(companion, target);
        decayRecentHarvestEdgeNeighborhoodPreference(companion, target);
        pruneBlockedLocalCandidates(companion);
        this.blockedLocalCandidates.removeIf(candidate -> candidate.position().equals(target));
        this.blockedLocalCandidates.add(new BlockedGatherCandidate(target.toImmutable(), companion.getWorld().getTime(), companion.getBlockPos().toImmutable()));
    }

    private boolean isBlockedLocalCandidate(BlockPos target, long gameTime) {
        return this.blockedLocalCandidates.stream()
            .anyMatch(candidate -> candidate.position().equals(target)
                && shouldKeepBlockedLocalCandidate(candidate.blockedAtTick(), gameTime));
    }

    private void pruneBlockedLocalCandidates(CompanionEntity companion) {
        long gameTime = companion.getWorld().getTime();
        List<BlockedGatherCandidate> expired = new ArrayList<>();
        this.blockedLocalCandidates.removeIf(candidate -> {
            boolean keep = shouldKeepBlockedLocalCandidate(candidate.blockedAtTick(), gameTime);
            if (!keep) {
                expired.add(candidate);
            }
            return !keep;
        });
        for (BlockedGatherCandidate candidate : expired) {
            if (shouldRequeueBlockedLocalCandidate(candidate.blockedFrom(), companion.getBlockPos())
                && this.currentTask != null) {
                BlockState state = companion.getWorld().getBlockState(candidate.position());
                if (matchesResource(this.currentTask.resourceQuery(), state) && canHarvest(companion, state)) {
                    enqueueReopenedLocalCandidate(candidate.position());
                }
            }
        }
    }

    private void rememberLocalFrontier(CompanionEntity companion, GatherTask task, BlockPos origin) {
        this.lastVerifiedGatherOrigin = origin == null ? null : origin.toImmutable();
        this.localFrontier.clear();
        if (origin == null) {
            this.reopenedLocalCandidates.clear();
            return;
        }
        mergeReopenedCandidatesIntoLocalFrontier(gatherFrontierCandidates(companion, task, origin));
    }

    private void enqueueReopenedLocalCandidate(BlockPos candidate) {
        if (candidate == null) {
            return;
        }
        if (this.localFrontier.contains(candidate) || this.reopenedLocalCandidates.contains(candidate)) {
            return;
        }
        this.reopenedLocalCandidates.add(candidate.toImmutable());
    }

    private void mergeReopenedCandidatesIntoLocalFrontier(List<BlockPos> freshCandidates) {
        for (BlockPos pos : mergeFrontierCandidates(freshCandidates, this.reopenedLocalCandidates)) {
            this.localFrontier.offer(pos.toImmutable());
        }
        this.reopenedLocalCandidates.clear();
    }

    static List<BlockPos> mergeFrontierCandidatesForTest(List<BlockPos> freshCandidates, List<BlockPos> reopenedCandidates) {
        return mergeFrontierCandidates(freshCandidates, reopenedCandidates);
    }

    static List<BlockPos> gatherFrontierCandidatesForTest(String query, List<BlockPos> candidates, BlockPos origin) {
        return gatherFrontierCandidates(query, candidates, origin);
    }

    static boolean shouldKeepBlockedLocalCandidateForTest(long blockedAtTick, long currentTick) {
        return shouldKeepBlockedLocalCandidate(blockedAtTick, currentTick);
    }

    static boolean shouldRequeueBlockedLocalCandidateForTest(BlockPos blockedFrom, BlockPos currentPos) {
        return shouldRequeueBlockedLocalCandidate(blockedFrom, currentPos);
    }

    private List<BlockPos> gatherFrontierCandidates(CompanionEntity companion, GatherTask task, BlockPos origin) {
        List<BlockPos> candidates = new ArrayList<>();
        for (BlockPos pos : BlockPos.iterateOutwards(origin, 2, 1, 2)) {
            if (pos.equals(origin)) {
                continue;
            }
            BlockState state = companion.getWorld().getBlockState(pos);
            if (matchesResource(task.resourceQuery(), state) && canHarvest(companion, state)) {
                candidates.add(pos.toImmutable());
            }
        }
        return gatherFrontierCandidates(task.resourceQuery(), candidates, origin);
    }

    private static List<BlockPos> gatherFrontierCandidates(String query, List<BlockPos> candidates, BlockPos origin) {
        return candidates.stream()
            .filter(pos -> origin == null || !pos.equals(origin))
            .sorted(Comparator
                .comparingDouble((BlockPos pos) -> pos.getSquaredDistance(origin))
                .thenComparingInt(pos -> Math.abs(pos.getY() - origin.getY())))
            .limit(LOCAL_GATHER_FRONTIER_LIMIT)
            .map(BlockPos::toImmutable)
            .toList();
    }

    private static List<BlockPos> mergeFrontierCandidates(List<BlockPos> freshCandidates, List<BlockPos> reopenedCandidates) {
        List<BlockPos> merged = new ArrayList<>();
        if (freshCandidates != null) {
            for (BlockPos pos : freshCandidates) {
                if (pos != null && merged.stream().noneMatch(pos::equals)) {
                    merged.add(pos.toImmutable());
                }
            }
        }
        if (reopenedCandidates != null) {
            for (BlockPos pos : reopenedCandidates) {
                if (pos != null && merged.stream().noneMatch(pos::equals)) {
                    merged.add(pos.toImmutable());
                }
            }
        }
        return merged.stream().limit(LOCAL_GATHER_FRONTIER_LIMIT).toList();
    }

    private List<BlockPos> gatherSearchAnchors(CompanionEntity companion, String resourceQuery, int searchRadius) {
        List<BlockPos> anchors = new ArrayList<>();
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner != null) {
            anchors.add(owner.getBlockPos().toImmutable());
        }
        BlockPos companionPos = companion.getBlockPos().toImmutable();
        if (anchors.stream().noneMatch(companionPos::equals)) {
            anchors.add(companionPos);
        }

        companion.getMemorySystem().snapshotPointsOfInterest().stream()
            .filter(poi -> gatherPoiKindsForQuery(resourceQuery).contains(poi.kind()))
            .filter(poi -> poi.position().isWithinDistance(companionPos, searchRadius + 20.0D)
                || (owner != null && poi.position().isWithinDistance(owner.getBlockPos(), searchRadius + 20.0D)))
            .sorted(Comparator
                .comparingLong((dev.aicompanion.mod.memory.PointOfInterestMemory poi) -> poi.lastSeenGameTime()).reversed()
                .thenComparingDouble(poi -> poi.position().getSquaredDistance(companionPos)))
            .map(poi -> poi.position().toImmutable())
            .forEach(pos -> {
                if (anchors.stream().noneMatch(pos::equals)) {
                    anchors.add(pos);
                }
            });
        return anchors;
    }

    private Optional<BlockPos> findTargetBlockNearAnchor(CompanionEntity companion, GatherTask task, BlockPos anchor) {
        return scanResources(companion, anchor, task.searchRadius(), task.resourceQuery()).stream().findFirst();
    }

    private Vec3d chooseLocalFrontierRepositionPoint(CompanionEntity companion, BlockPos target) {
        if (target == null) {
            return null;
        }
        if (!hasExposedGatherFace(companion, target)) {
            return null;
        }
        Vec3d targetCenter = Vec3d.ofCenter(target);
        Vec3d toTarget = targetCenter.subtract(companion.getPos());
        Vec3d horizontal = new Vec3d(toTarget.x, 0.0D, toTarget.z);
        if (horizontal.lengthSquared() < 0.0001D) {
            horizontal = new Vec3d(1.0D, 0.0D, 0.0D);
        }
        Vec3d forward = horizontal.normalize();
        Vec3d lateral = new Vec3d(-forward.z, 0.0D, forward.x);
        Vec3d anchor = targetCenter.subtract(forward.multiply(1.2D));
        List<Vec3d> candidates = new ArrayList<>();
        candidates.add(anchor.add(lateral.multiply(LOCAL_REPOSITION_OFFSET)));
        candidates.add(anchor.subtract(lateral.multiply(LOCAL_REPOSITION_OFFSET)));
        candidates.add(anchor);
        appendVerticalLocalRepositionCandidates(companion, target, candidates);
        Vec3d best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (Vec3d candidate : candidates) {
            BlockPos candidatePos = BlockPos.ofFloored(candidate);
            if (!isWalkableGatherStandPoint(companion, candidatePos)) {
                continue;
            }
            double score = -candidate.squaredDistanceTo(targetCenter);
            VerticalRetryStyle retryStyle = classifyVerticalRetryStyle(companion.getBlockY(), target.getY(), candidatePos.getY());
            VerticalRetryEdgeSide retryEdgeSide = classifyVerticalRetryEdgeSide(companion.getBlockY(), target.getY(), candidatePos.getY());
            if (shouldPreferVerticalLocalReposition(companion.getBlockY(), target.getY())) {
                score += verticalLocalRepositionBias(
                    companion.getBlockY(),
                    target.getY(),
                    candidatePos.getY()
                );
                score += verticalRetryStyleCooldownPenalty(retryStyle, retryEdgeSide, companion.getWorld().getTime());
                score += recentHarvestEdgeNeighborhoodBias(retryEdgeSide, companion.getWorld().getTime());
                Direction candidateDirection = classifyHorizontalFaceDirection(target, candidatePos);
                boolean verticalSideCandidate = isVerticalSideCandidate(companion.getBlockY(), target.getY(), candidatePos.getY());
                score += recentHorizontalFaceReopenBias(
                    verticalSideCandidate,
                    candidateDirection,
                    companion.getWorld().getTime()
                );
                score += failedHorizontalFaceDirectionPenalty(target, candidateDirection, companion.getWorld().getTime());
                Direction ownerDirection = ownerFacingHorizontalDirection(companion, targetCenter);
                score += alternateReopenedFacePriorityBias(target, verticalSideCandidate, candidateDirection, companion.getWorld().getTime());
                score += anchorAwareAlternateFacePriorityBias(companion, targetCenter, target, verticalSideCandidate, candidateDirection, retryEdgeSide, ownerDirection, companion.getWorld().getTime());
                score += ownerCoherentLocalContinuationBias(candidateDirection, ownerDirection);
                score += anchorCoherentLocalContinuationBias(targetCenter, candidateDirection);
            }
            if (score > bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        return best;
    }

    private boolean hasExposedGatherFace(CompanionEntity companion, BlockPos target) {
        return countExposedGatherFaces(companion, target) > 0;
    }

    private int countHorizontalExposedGatherFaces(CompanionEntity companion, BlockPos target) {
        int mask = horizontalExposedFaceMask(companion, target);
        int count = 0;
        for (Direction direction : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            if ((mask & horizontalFaceDirectionMask(direction)) != 0) {
                count++;
            }
        }
        return count;
    }

    private static int horizontalExposedFaceMask(CompanionEntity companion, BlockPos target) {
        if (target == null) {
            return 0;
        }
        var world = companion.getWorld();
        int mask = 0;
        for (Direction direction : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            if (!world.getBlockState(target.offset(direction)).blocksMovement()) {
                mask |= horizontalFaceDirectionMask(direction);
            }
        }
        return mask;
    }

    private int countExposedGatherFaces(CompanionEntity companion, BlockPos target) {
        if (target == null) {
            return 0;
        }
        var world = companion.getWorld();
        int count = 0;
        for (Direction direction : Direction.values()) {
            if (direction == Direction.DOWN) {
                continue;
            }
            if (!world.getBlockState(target.offset(direction)).blocksMovement()) {
                count++;
            }
        }
        return count;
    }

    private void appendVerticalLocalRepositionCandidates(CompanionEntity companion, BlockPos target, List<Vec3d> candidates) {
        if (!shouldPreferVerticalLocalReposition(companion.getBlockY(), target.getY())) {
            return;
        }
        boolean targetAbove = target.getY() > companion.getBlockY();
        for (Direction direction : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            BlockPos side = target.offset(direction);
            BlockPos stand = targetAbove ? side : side.up();
            candidates.add(Vec3d.ofCenter(stand));
        }
    }

    static boolean shouldPreferVerticalLocalRepositionForTest(int companionY, int targetY) {
        return shouldPreferVerticalLocalReposition(companionY, targetY);
    }

    static double verticalLocalRepositionBiasForTest(int companionY, int targetY, int candidateY) {
        return verticalLocalRepositionBias(companionY, targetY, candidateY);
    }


    static int verticalRetryStyleCodeForTest(int companionY, int targetY, int candidateY) {
        return classifyVerticalRetryStyle(companionY, targetY, candidateY).code();
    }

    static int verticalRetryFailureCauseCodeForTest(boolean navigationIdle) {
        return classifyVerticalRetryFailureCause(navigationIdle).code();
    }

    static int verticalRetryEdgeSideCodeForTest(int companionY, int targetY, int candidateY) {
        return classifyVerticalRetryEdgeSide(companionY, targetY, candidateY).code();
    }

    static double verticalRetryStyleCooldownPenaltyForTest(int retryStyleCode, int cooledStyleCode, int retryFailureCauseCode, int cooledFailureCauseCode, int retryEdgeSideCode, int cooledEdgeSideCode, long cooledTicksAgo) {
        return verticalRetryStyleCooldownPenalty(
            VerticalRetryStyle.fromCode(retryStyleCode),
            VerticalRetryStyle.fromCode(cooledStyleCode),
            VerticalRetryFailureCause.fromCode(retryFailureCauseCode),
            VerticalRetryFailureCause.fromCode(cooledFailureCauseCode),
            VerticalRetryEdgeSide.fromCode(retryEdgeSideCode),
            VerticalRetryEdgeSide.fromCode(cooledEdgeSideCode),
            cooledTicksAgo
        );
    }

    static double recentHarvestEdgeNeighborhoodBiasForTest(int retryEdgeSideCode, int verifiedEdgeSideCode, int failureCount, long verifiedTicksAgo) {
        return recentHarvestEdgeNeighborhoodBias(
            VerticalRetryEdgeSide.fromCode(retryEdgeSideCode),
            VerticalRetryEdgeSide.fromCode(verifiedEdgeSideCode),
            failureCount,
            verifiedTicksAgo
        );
    }


    static int adjustRecentHarvestEdgeFailureCountOnProgressForTest(int failureCount, double progressDistanceSq, int exposedFaceCount) {
        return adjustRecentHarvestEdgeFailureCountOnProgress(
            failureCount,
            progressRecoveryDepth(progressDistanceSq) + faceQualityRecoveryBonus(exposedFaceCount)
        );
    }

    static int adjustAlternateHorizontalFaceFailureCountOnProgressForTest(int failureCount, double progressDistanceSq, int exposedFaceCount, boolean sameDirectionFaceExposed, int standOptionCount, int sameBandStandOptionCount) {
        return adjustRecentHarvestEdgeFailureCountOnProgress(
            failureCount,
            progressRecoveryDepth(progressDistanceSq)
                + faceQualityRecoveryBonus(exposedFaceCount)
                + sameDirectionFaceQualityRecoveryBonus(sameDirectionFaceExposed)
                + sameDirectionStandOptionRecoveryBonus(standOptionCount)
                + sameDirectionHeightBandRecoveryBonus(sameBandStandOptionCount)
        );
    }

    static int sameDirectionFaceQualityRecoveryBonusForTest(boolean sameDirectionFaceExposed) {
        return sameDirectionFaceQualityRecoveryBonus(sameDirectionFaceExposed);
    }

    static int sameDirectionStandOptionRecoveryBonusForTest(int standOptionCount) {
        return sameDirectionStandOptionRecoveryBonus(standOptionCount);
    }

    static int sameDirectionHeightBandRecoveryBonusForTest(int sameBandStandOptionCount) {
        return sameDirectionHeightBandRecoveryBonus(sameBandStandOptionCount);
    }

    static int sameDirectionHeightBandStabilityBonusForTest(int continuityStreak, long continuityTicksAgo) {
        return sameDirectionHeightBandStabilityBonus(continuityStreak, continuityTicksAgo);
    }

    static double recentLocalProgressDirectionBiasForTest(long progressTicksAgo) {
        return recentLocalProgressDirectionBias(progressTicksAgo);
    }

    static long refreshRecentLocalProgressTicksAgoForTest(long progressTicksAgo, boolean verifiedSameFaceHarvestSuccess, int verifiedHarvestDepth, int verifiedHarvestStreak, int verifiedMaterialGain) {
        return refreshRecentLocalProgressTicksAgo(progressTicksAgo, verifiedSameFaceHarvestSuccess, verifiedHarvestDepth, verifiedHarvestStreak, verifiedMaterialGain);
    }

    static double ownerCoherentLocalContinuationBiasForTest(int candidateDirectionCode, int ownerDirectionCode) {
        return ownerCoherentLocalContinuationBias(
            horizontalFaceDirectionFromCode(candidateDirectionCode),
            horizontalFaceDirectionFromCode(ownerDirectionCode)
        );
    }

    static double anchorCoherentLocalContinuationBiasForTest(int candidateDirectionCode, int anchorDirectionCode) {
        return anchorCoherentLocalContinuationBias(
            horizontalFaceDirectionFromCode(candidateDirectionCode),
            horizontalFaceDirectionFromCode(anchorDirectionCode)
        );
    }

    static double anchorAwareAlternateFacePriorityBiasForTest(boolean verticalSideCandidate, int candidateDirectionCode, int reopenedDirectionCode, int cooledDirectionCode, int anchorDirectionCode, int ownerDirectionCode, int progressDirectionCode, int candidateEdgeSideOrdinal, int continuityEdgeSideOrdinal, int continuityStreak, int standOptionCount, int sameBandStandOptionCount, long progressTicksAgo, long verifiedHarvestTicksAgo, int verifiedHarvestDepth, int verifiedHarvestStreak, int verifiedMaterialGain, long continuityTicksAgo, long reopenedTicksAgo, long cooledTicksAgo, int failureCount) {
        return anchorAwareAlternateFacePriorityBias(
            verticalSideCandidate,
            horizontalFaceDirectionFromCode(candidateDirectionCode),
            verticalRetryEdgeSideFromOrdinal(candidateEdgeSideOrdinal),
            horizontalFaceDirectionFromCode(reopenedDirectionCode),
            horizontalFaceDirectionFromCode(cooledDirectionCode),
            horizontalFaceDirectionFromCode(anchorDirectionCode),
            horizontalFaceDirectionFromCode(ownerDirectionCode),
            horizontalFaceDirectionFromCode(progressDirectionCode),
            horizontalFaceDirectionFromCode(reopenedDirectionCode),
            verticalRetryEdgeSideFromOrdinal(continuityEdgeSideOrdinal),
            continuityStreak,
            standOptionCount,
            sameBandStandOptionCount,
            progressTicksAgo,
            verifiedHarvestTicksAgo,
            horizontalFaceDirectionFromCode(reopenedDirectionCode),
            verifiedHarvestDepth,
            verifiedHarvestStreak,
            verifiedMaterialGain,
            continuityTicksAgo,
            reopenedTicksAgo,
            cooledTicksAgo,
            failureCount
        );
    }

    static int faceQualityRecoveryBonusForTest(int exposedFaceCount) {
        return faceQualityRecoveryBonus(exposedFaceCount);
    }

    static int horizontalFaceDirectionCodeForTest(int dx, int dz) {
        return horizontalFaceDirectionCode(classifyHorizontalFaceDirection(BlockPos.ORIGIN, BlockPos.ORIGIN.add(dx, 0, dz)));
    }

    static double recentHorizontalFaceReopenBiasForTest(boolean verticalSideCandidate, int candidateDirectionCode, int reopenedDirectionCode, long reopenedTicksAgo) {
        return recentHorizontalFaceReopenBias(
            verticalSideCandidate,
            horizontalFaceDirectionFromCode(candidateDirectionCode),
            horizontalFaceDirectionFromCode(reopenedDirectionCode),
            reopenedTicksAgo
        );
    }

    static double failedHorizontalFaceDirectionPenaltyForTest(boolean sameTarget, int candidateDirectionCode, int cooledDirectionCode, long cooledTicksAgo) {
        return failedHorizontalFaceDirectionPenalty(
            sameTarget,
            horizontalFaceDirectionFromCode(candidateDirectionCode),
            horizontalFaceDirectionFromCode(cooledDirectionCode),
            cooledTicksAgo
        );
    }

    static double alternateReopenedFacePriorityBiasForTest(boolean sameTarget, boolean verticalSideCandidate, int candidateDirectionCode, int reopenedDirectionCode, int cooledDirectionCode, long reopenedTicksAgo, long cooledTicksAgo, int failureCount) {
        return alternateReopenedFacePriorityBias(
            sameTarget,
            verticalSideCandidate,
            horizontalFaceDirectionFromCode(candidateDirectionCode),
            horizontalFaceDirectionFromCode(reopenedDirectionCode),
            horizontalFaceDirectionFromCode(cooledDirectionCode),
            reopenedTicksAgo,
            cooledTicksAgo,
            failureCount
        );
    }

    static long burnedRecentHorizontalFaceReopenAgeForTest() {
        return LOCAL_VERTICAL_RETRY_STYLE_COOLDOWN_TICKS + 1L;
    }

    private static boolean shouldPreferVerticalLocalReposition(int companionY, int targetY) {
        return companionY != targetY && Math.abs(targetY - companionY) <= 1;
    }

    private static VerticalRetryStyle classifyVerticalRetryStyle(int companionY, int targetY, int candidateY) {
        if (!shouldPreferVerticalLocalReposition(companionY, targetY) || Math.abs(candidateY - targetY) > 1) {
            return VerticalRetryStyle.NONE;
        }
        if (targetY > companionY) {
            return candidateY >= targetY ? VerticalRetryStyle.UPWARD : VerticalRetryStyle.NONE;
        }
        return candidateY <= targetY ? VerticalRetryStyle.DOWNWARD : VerticalRetryStyle.NONE;
    }

    private void rememberFailedVerticalRetryStyle(CompanionEntity companion, boolean navigationIdle) {
        if (this.activeVerticalRetryStyle == VerticalRetryStyle.NONE) {
            return;
        }
        this.cooledVerticalRetryStyle = this.activeVerticalRetryStyle;
        this.cooledVerticalRetryFailureCause = classifyVerticalRetryFailureCause(navigationIdle);
        this.cooledVerticalRetryEdgeSide = this.activeVerticalRetryEdgeSide;
        this.cooledVerticalRetryStyleTick = companion.getWorld().getTime();
        this.activeVerticalRetryStyle = VerticalRetryStyle.NONE;
        this.activeVerticalRetryEdgeSide = VerticalRetryEdgeSide.NONE;
        this.activeHorizontalFaceDirection = null;
    }

    private double verticalRetryStyleCooldownPenalty(VerticalRetryStyle retryStyle, VerticalRetryEdgeSide retryEdgeSide, long currentTick) {
        return verticalRetryStyleCooldownPenalty(
            retryStyle,
            this.cooledVerticalRetryStyle,
            VerticalRetryFailureCause.NONE,
            this.cooledVerticalRetryFailureCause,
            retryEdgeSide,
            this.cooledVerticalRetryEdgeSide,
            currentTick - this.cooledVerticalRetryStyleTick
        );
    }

    private double recentHarvestEdgeNeighborhoodBias(VerticalRetryEdgeSide retryEdgeSide, long currentTick) {
        return recentHarvestEdgeNeighborhoodBias(
            retryEdgeSide,
            this.lastVerifiedHarvestEdgeSide,
            this.lastVerifiedHarvestEdgeFailureCount,
            currentTick - this.lastVerifiedHarvestEdgeTick
        );
    }

    private void decayRecentHarvestEdgeNeighborhoodPreference(CompanionEntity companion, BlockPos target) {
        if (this.lastVerifiedHarvestEdgeSide == VerticalRetryEdgeSide.NONE || target == null) {
            return;
        }
        long age = companion.getWorld().getTime() - this.lastVerifiedHarvestEdgeTick;
        if (age < 0L || age > LOCAL_VERTICAL_RETRY_STYLE_COOLDOWN_TICKS) {
            return;
        }
        VerticalRetryEdgeSide blockedEdgeSide = classifyVerticalRetryEdgeSide(companion.getBlockY(), target.getY(), target.getY());
        if (blockedEdgeSide == this.lastVerifiedHarvestEdgeSide) {
            this.lastVerifiedHarvestEdgeFailureCount = Math.min(this.lastVerifiedHarvestEdgeFailureCount + 1, 3);
        }
    }


    private void burnRecentHorizontalFaceReopenFreshness(CompanionEntity companion, BlockPos target) {
        if (!this.currentTargetFromLocalFrontier || target == null || this.lastObservedHorizontalFaceTarget == null) {
            return;
        }
        long reopenedAge = companion.getWorld().getTime() - this.recentHorizontalFaceReopenTick;
        if (reopenedAge < 0L || reopenedAge > LOCAL_VERTICAL_RETRY_STYLE_COOLDOWN_TICKS) {
            return;
        }
        if (target.equals(this.lastObservedHorizontalFaceTarget)
            && this.activeHorizontalFaceDirection != null
            && this.activeHorizontalFaceDirection == this.recentHorizontalFaceDirection
            && countHorizontalExposedGatherFaces(companion, target) > 0) {
            this.recentHorizontalFaceReopenTick = companion.getWorld().getTime() - LOCAL_VERTICAL_RETRY_STYLE_COOLDOWN_TICKS - 1L;
        }
    }


    private void rememberFailedHorizontalFaceDirection(CompanionEntity companion, BlockPos target) {
        if (!this.currentTargetFromLocalFrontier || target == null || this.activeHorizontalFaceDirection == null) {
            return;
        }
        if (!target.equals(this.currentTarget) || countHorizontalExposedGatherFaces(companion, target) < 2) {
            return;
        }
        this.cooledHorizontalFaceTarget = target.toImmutable();
        this.cooledHorizontalFaceDirection = this.activeHorizontalFaceDirection;
        this.cooledHorizontalFaceTick = companion.getWorld().getTime();
    }

    private void rememberFailedAlternateHorizontalFace(CompanionEntity companion, BlockPos target) {
        if (!this.currentTargetFromLocalFrontier || target == null || this.activeHorizontalFaceDirection == null) {
            return;
        }
        if (!target.equals(this.currentTarget)
            || !target.equals(this.cooledHorizontalFaceTarget)
            || this.recentHorizontalFaceDirection == null
            || this.activeHorizontalFaceDirection != this.recentHorizontalFaceDirection
            || this.activeHorizontalFaceDirection == this.cooledHorizontalFaceDirection) {
            return;
        }
        long reopenedAge = companion.getWorld().getTime() - this.recentHorizontalFaceReopenTick;
        if (reopenedAge < 0L || reopenedAge > LOCAL_VERTICAL_RETRY_STYLE_COOLDOWN_TICKS) {
            return;
        }
        if (!target.equals(this.alternateHorizontalFaceFailureTarget)
            || this.activeHorizontalFaceDirection != this.alternateHorizontalFaceFailureDirection
            || companion.getWorld().getTime() - this.alternateHorizontalFaceFailureTick > LOCAL_VERTICAL_RETRY_STYLE_COOLDOWN_TICKS) {
            this.alternateHorizontalFaceFailureCount = 0;
        }
        this.alternateHorizontalFaceFailureTarget = target.toImmutable();
        this.alternateHorizontalFaceFailureDirection = this.activeHorizontalFaceDirection;
        this.alternateHorizontalFaceFailureTick = companion.getWorld().getTime();
        this.alternateHorizontalFaceFailureCount = Math.min(this.alternateHorizontalFaceFailureCount + 1, 3);
    }

    private void trackRecentHeightBandContinuity(CompanionEntity companion) {
        if (!this.currentTargetFromLocalFrontier
            || this.currentTarget == null
            || this.activeHorizontalFaceDirection == null
            || this.activeVerticalRetryEdgeSide == VerticalRetryEdgeSide.NONE
            || countDirectionalStandOptionsOnHeightBand(companion, this.currentTarget, this.activeHorizontalFaceDirection, this.activeVerticalRetryEdgeSide) <= 0) {
            this.recentHeightBandContinuityTarget = null;
            this.recentHeightBandContinuityDirection = null;
            this.recentHeightBandContinuityEdgeSide = VerticalRetryEdgeSide.NONE;
            this.recentHeightBandContinuityStreak = 0;
            this.recentHeightBandContinuityTick = 0L;
            return;
        }
        long now = companion.getWorld().getTime();
        if (this.currentTarget.equals(this.recentHeightBandContinuityTarget)
            && this.activeHorizontalFaceDirection == this.recentHeightBandContinuityDirection
            && this.activeVerticalRetryEdgeSide == this.recentHeightBandContinuityEdgeSide
            && (this.recentHeightBandContinuityTick == 0L || now - this.recentHeightBandContinuityTick <= 5L)) {
            this.recentHeightBandContinuityStreak = Math.min(this.recentHeightBandContinuityStreak + 1, 3);
        } else {
            this.recentHeightBandContinuityStreak = 1;
        }
        this.recentHeightBandContinuityTarget = this.currentTarget.toImmutable();
        this.recentHeightBandContinuityDirection = this.activeHorizontalFaceDirection;
        this.recentHeightBandContinuityEdgeSide = this.activeVerticalRetryEdgeSide;
        this.recentHeightBandContinuityTick = now;
    }

    private void trackRecentHorizontalFaceReopen(CompanionEntity companion) {
        if (this.currentTarget == null) {
            this.lastObservedHorizontalFaceTarget = null;
            this.lastObservedHorizontalFaceCount = 0;
            this.lastObservedHorizontalFaceMask = 0;
            this.recentHorizontalFaceDirection = null;
            this.recentHorizontalFaceReopenTick = 0L;
            this.alternateHorizontalFaceFailureTarget = null;
            this.alternateHorizontalFaceFailureDirection = null;
            this.alternateHorizontalFaceFailureCount = 0;
            this.alternateHorizontalFaceFailureTick = 0L;
            return;
        }
        BlockPos target = this.currentTarget.toImmutable();
        int currentHorizontalFaceMask = horizontalExposedFaceMask(companion, target);
        int currentHorizontalFaceCount = countHorizontalExposedGatherFaces(companion, target);
        if (!target.equals(this.lastObservedHorizontalFaceTarget)) {
            this.lastObservedHorizontalFaceTarget = target;
            this.lastObservedHorizontalFaceCount = currentHorizontalFaceCount;
            this.lastObservedHorizontalFaceMask = currentHorizontalFaceMask;
            this.recentHorizontalFaceDirection = null;
            this.recentHorizontalFaceReopenTick = 0L;
            this.alternateHorizontalFaceFailureTarget = null;
            this.alternateHorizontalFaceFailureDirection = null;
            this.alternateHorizontalFaceFailureCount = 0;
            this.alternateHorizontalFaceFailureTick = 0L;
            return;
        }
        int reopenedMask = currentHorizontalFaceMask & ~this.lastObservedHorizontalFaceMask;
        if (reopenedMask != 0) {
            Direction reopenedDirection = firstHorizontalFaceDirectionFromMask(reopenedMask);
            if (reopenedDirection != this.recentHorizontalFaceDirection) {
                this.alternateHorizontalFaceFailureTarget = null;
                this.alternateHorizontalFaceFailureDirection = null;
                this.alternateHorizontalFaceFailureCount = 0;
                this.alternateHorizontalFaceFailureTick = 0L;
            }
            this.recentHorizontalFaceDirection = reopenedDirection;
            this.recentHorizontalFaceReopenTick = companion.getWorld().getTime();
        }
        this.lastObservedHorizontalFaceCount = currentHorizontalFaceCount;
        this.lastObservedHorizontalFaceMask = currentHorizontalFaceMask;
    }

    private void restoreRecentHarvestEdgeNeighborhoodConfidence(CompanionEntity companion, double progressDistanceSq) {
        if (!this.currentTargetFromLocalFrontier || this.currentTarget == null || this.lastVerifiedHarvestEdgeFailureCount <= 0) {
            return;
        }
        long age = companion.getWorld().getTime() - this.lastVerifiedHarvestEdgeTick;
        if (age < 0L || age > LOCAL_VERTICAL_RETRY_STYLE_COOLDOWN_TICKS) {
            return;
        }
        VerticalRetryEdgeSide targetEdgeSide = classifyVerticalRetryEdgeSide(companion.getBlockY(), this.currentTarget.getY(), this.currentTarget.getY());
        if (targetEdgeSide == this.lastVerifiedHarvestEdgeSide) {
            this.lastVerifiedHarvestEdgeFailureCount = adjustRecentHarvestEdgeFailureCountOnProgress(
                this.lastVerifiedHarvestEdgeFailureCount,
                progressRecoveryDepth(progressDistanceSq) + faceQualityRecoveryBonus(countExposedGatherFaces(companion, this.currentTarget))
            );
        }
    }

    private void restoreAlternateHorizontalFaceConfidence(CompanionEntity companion, double progressDistanceSq) {
        if (!this.currentTargetFromLocalFrontier
            || this.currentTarget == null
            || this.activeHorizontalFaceDirection == null
            || this.alternateHorizontalFaceFailureCount <= 0
            || this.alternateHorizontalFaceFailureTarget == null
            || this.alternateHorizontalFaceFailureDirection == null) {
            return;
        }
        long failureAge = companion.getWorld().getTime() - this.alternateHorizontalFaceFailureTick;
        long reopenAge = companion.getWorld().getTime() - this.recentHorizontalFaceReopenTick;
        if (failureAge < 0L || failureAge > LOCAL_VERTICAL_RETRY_STYLE_COOLDOWN_TICKS
            || reopenAge < 0L || reopenAge > LOCAL_VERTICAL_RETRY_STYLE_COOLDOWN_TICKS) {
            return;
        }
        if (this.currentTarget.equals(this.alternateHorizontalFaceFailureTarget)
            && this.activeHorizontalFaceDirection == this.alternateHorizontalFaceFailureDirection
            && this.activeHorizontalFaceDirection == this.recentHorizontalFaceDirection) {
            this.alternateHorizontalFaceFailureCount = adjustRecentHarvestEdgeFailureCountOnProgress(
                this.alternateHorizontalFaceFailureCount,
                progressRecoveryDepth(progressDistanceSq)
                    + faceQualityRecoveryBonus(countExposedGatherFaces(companion, this.currentTarget))
                    + sameDirectionFaceQualityRecoveryBonus(horizontalFaceDirectionIsExposed(companion, this.currentTarget, this.activeHorizontalFaceDirection))
                    + sameDirectionStandOptionRecoveryBonus(countDirectionalStandOptions(companion, this.currentTarget, this.activeHorizontalFaceDirection))
                    + sameDirectionHeightBandRecoveryBonus(countDirectionalStandOptionsOnHeightBand(companion, this.currentTarget, this.activeHorizontalFaceDirection, this.activeVerticalRetryEdgeSide))
                    + sameDirectionHeightBandStabilityBonus(recentHeightBandContinuityStreak(companion), companion.getWorld().getTime() - this.recentHeightBandContinuityTick)
            );
        }
    }

    private double searchProgressDistanceSq(CompanionEntity companion) {
        if (this.lastSearchProgressPos == null) {
            return Double.POSITIVE_INFINITY;
        }
        return companion.getBlockPos().getSquaredDistance(this.lastSearchProgressPos);
    }

    private static int adjustRecentHarvestEdgeFailureCountOnProgress(int failureCount, int recoveredUnits) {
        return Math.max(0, failureCount - Math.max(1, recoveredUnits));
    }

    private static int progressRecoveryDepth(double progressDistanceSq) {
        return progressDistanceSq >= 9.0D ? 2 : 1;
    }

    private static int faceQualityRecoveryBonus(int exposedFaceCount) {
        return exposedFaceCount >= 2 ? 1 : 0;
    }

    private static int sameDirectionFaceQualityRecoveryBonus(boolean sameDirectionFaceExposed) {
        return sameDirectionFaceExposed ? 1 : 0;
    }

    private static int sameDirectionStandOptionRecoveryBonus(int standOptionCount) {
        return standOptionCount >= 2 ? 1 : 0;
    }

    private static int sameDirectionHeightBandRecoveryBonus(int sameBandStandOptionCount) {
        return sameBandStandOptionCount >= 1 ? 1 : 0;
    }

    private static int sameDirectionHeightBandStabilityBonus(int continuityStreak, long continuityTicksAgo) {
        if (continuityStreak < 2) {
            return 0;
        }
        if (continuityTicksAgo < 0L || continuityTicksAgo > 5L) {
            return 0;
        }
        return 1;
    }


    private static double recentLocalProgressDirectionBias(long progressTicksAgo) {
        if (progressTicksAgo < 0L || progressTicksAgo > 12L) {
            return 0.0D;
        }
        double normalized = 1.0D - (progressTicksAgo / 12.0D);
        return Math.max(0.005D, 0.005D + (normalized * 0.015D));
    }

    private static long refreshRecentLocalProgressTicksAgo(long progressTicksAgo, boolean verifiedSameFaceHarvestSuccess, int verifiedHarvestDepth, int verifiedHarvestStreak, int verifiedMaterialGain) {
        if (!verifiedSameFaceHarvestSuccess) {
            return progressTicksAgo;
        }
        long refreshCap = verifiedHarvestDepth >= 3 ? 0L : verifiedHarvestDepth >= 2 ? 1L : 2L;
        if (verifiedHarvestStreak >= 3) {
            refreshCap = 0L;
        } else if (verifiedHarvestStreak == 2) {
            refreshCap = Math.min(refreshCap, 1L);
        }
        if (verifiedMaterialGain >= 4) {
            refreshCap = 0L;
        } else if (verifiedMaterialGain >= 2) {
            refreshCap = Math.min(refreshCap, 1L);
        }
        if (progressTicksAgo < 0L) {
            return refreshCap;
        }
        return Math.min(progressTicksAgo, refreshCap);
    }

    private double anchorCoherentLocalContinuationBias(Vec3d targetCenter, Direction candidateDirection) {
        if (targetCenter == null || this.currentSearchAnchor == null) {
            return 0.0D;
        }
        return anchorCoherentLocalContinuationBias(candidateDirection, anchorFacingHorizontalDirection(targetCenter, this.currentSearchAnchor));
    }

    private double anchorAwareAlternateFacePriorityBias(CompanionEntity companion, Vec3d targetCenter, BlockPos target, boolean verticalSideCandidate, Direction candidateDirection, VerticalRetryEdgeSide candidateEdgeSide, Direction ownerDirection, long currentTick) {
        if (companion == null || targetCenter == null || this.currentSearchAnchor == null) {
            return 0.0D;
        }
        return anchorAwareAlternateFacePriorityBias(
            verticalSideCandidate,
            candidateDirection,
            candidateEdgeSide,
            this.recentHorizontalFaceDirection,
            this.cooledHorizontalFaceDirection,
            anchorFacingHorizontalDirection(targetCenter, this.currentSearchAnchor),
            ownerDirection,
            recentLocalProgressDirection(target),
            this.recentHeightBandContinuityDirection,
            this.recentHeightBandContinuityEdgeSide,
            this.recentHeightBandContinuityStreak,
            countDirectionalStandOptions(companion, target, candidateDirection),
            countDirectionalStandOptionsOnHeightBand(companion, target, candidateDirection, candidateEdgeSide),
            currentTick - this.lastSearchProgressTick,
            currentTick - this.recentVerifiedSameFaceHarvestTick,
            this.recentVerifiedSameFaceHarvestDirection,
            this.recentVerifiedSameFaceHarvestDepth,
            this.recentVerifiedSameFaceHarvestStreak,
            this.recentVerifiedSameFaceMaterialGain,
            currentTick - this.recentHeightBandContinuityTick,
            currentTick - this.recentHorizontalFaceReopenTick,
            currentTick - this.cooledHorizontalFaceTick,
            this.alternateHorizontalFaceFailureCount
        );
    }

    private static double ownerCoherentLocalContinuationBias(Direction candidateDirection, Direction ownerDirection) {
        if (candidateDirection == null || ownerDirection == null) {
            return 0.0D;
        }
        return candidateDirection == ownerDirection ? 0.12D : 0.0D;
    }

    private static double anchorCoherentLocalContinuationBias(Direction candidateDirection, Direction anchorDirection) {
        if (candidateDirection == null || anchorDirection == null) {
            return 0.0D;
        }
        return candidateDirection == anchorDirection ? 0.08D : 0.0D;
    }

    private static double anchorAwareAlternateFacePriorityBias(
        boolean verticalSideCandidate,
        Direction candidateDirection,
        VerticalRetryEdgeSide candidateEdgeSide,
        Direction reopenedDirection,
        Direction cooledDirection,
        Direction anchorDirection,
        Direction ownerDirection,
        Direction progressDirection,
        Direction continuityDirection,
        VerticalRetryEdgeSide continuityEdgeSide,
        int continuityStreak,
        int standOptionCount,
        int sameBandStandOptionCount,
        long progressTicksAgo,
        long verifiedHarvestTicksAgo,
        Direction verifiedHarvestDirection,
        int verifiedHarvestDepth,
        int verifiedHarvestStreak,
        int verifiedMaterialGain,
        long continuityTicksAgo,
        long reopenedTicksAgo,
        long cooledTicksAgo,
        int failureCount
    ) {
        if (!verticalSideCandidate || candidateDirection == null || reopenedDirection == null || cooledDirection == null || anchorDirection == null) {
            return 0.0D;
        }
        if (candidateDirection != reopenedDirection || candidateDirection == cooledDirection) {
            return 0.0D;
        }
        if (reopenedTicksAgo < 0L || reopenedTicksAgo > 40L || cooledTicksAgo < 0L || cooledTicksAgo > 40L) {
            return 0.0D;
        }
        double base = Math.max(0.0D, 0.06D - (failureCount * 0.02D));
        if (base <= 0.0D) {
            return 0.0D;
        }
        double score;
        if (candidateDirection == anchorDirection) {
            score = base + (candidateDirection == ownerDirection ? 0.03D : 0.0D);
        } else {
            score = candidateDirection == ownerDirection ? -0.01D : -0.03D;
        }
        if (candidateDirection == progressDirection) {
            boolean verifiedSameFaceHarvestSuccess = candidateDirection == verifiedHarvestDirection
                && verifiedHarvestTicksAgo >= 0L
                && verifiedHarvestTicksAgo <= 20L;
            score += recentLocalProgressDirectionBias(
                refreshRecentLocalProgressTicksAgo(progressTicksAgo, verifiedSameFaceHarvestSuccess, verifiedHarvestDepth, verifiedHarvestStreak, verifiedMaterialGain)
            );
        }
        if (candidateDirection == continuityDirection
            && candidateEdgeSide != null
            && candidateEdgeSide != VerticalRetryEdgeSide.NONE
            && candidateEdgeSide == continuityEdgeSide
            && sameDirectionHeightBandStabilityBonus(continuityStreak, continuityTicksAgo) > 0) {
            score += 0.03D;
        }
        if (standOptionCount >= 2) {
            score += 0.02D;
        }
        if (sameBandStandOptionCount >= 1) {
            score += 0.02D;
        }
        return score;
    }

    private static VerticalRetryEdgeSide verticalRetryEdgeSideFromOrdinal(int ordinal) {
        if (ordinal < 0 || ordinal >= VerticalRetryEdgeSide.values().length) {
            return VerticalRetryEdgeSide.NONE;
        }
        return VerticalRetryEdgeSide.values()[ordinal];
    }

    private static int horizontalFaceDirectionMask(Direction direction) {
        return switch (direction) {
            case NORTH -> 1;
            case SOUTH -> 2;
            case WEST -> 4;
            case EAST -> 8;
            default -> 0;
        };
    }

    private static int horizontalFaceDirectionCode(Direction direction) {
        return direction == null ? 0 : horizontalFaceDirectionMask(direction);
    }

    private static Direction horizontalFaceDirectionFromCode(int code) {
        return switch (code) {
            case 1 -> Direction.NORTH;
            case 2 -> Direction.SOUTH;
            case 4 -> Direction.WEST;
            case 8 -> Direction.EAST;
            default -> null;
        };
    }

    private static Direction firstHorizontalFaceDirectionFromMask(int mask) {
        for (Direction direction : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            if ((mask & horizontalFaceDirectionMask(direction)) != 0) {
                return direction;
            }
        }
        return null;
    }

    private static boolean horizontalFaceDirectionIsExposed(CompanionEntity companion, BlockPos target, Direction direction) {
        return companion != null
            && target != null
            && direction != null
            && (horizontalExposedFaceMask(companion, target) & horizontalFaceDirectionMask(direction)) != 0;
    }

    private int countDirectionalStandOptions(CompanionEntity companion, BlockPos target, Direction direction) {
        if (companion == null || target == null || direction == null) {
            return 0;
        }
        int count = 0;
        BlockPos side = target.offset(direction);
        if (isWalkableGatherStandPoint(companion, side)) {
            count++;
        }
        BlockPos sideUp = side.up();
        if (!sideUp.equals(side) && isWalkableGatherStandPoint(companion, sideUp)) {
            count++;
        }
        return count;
    }

    private int countDirectionalStandOptionsOnHeightBand(CompanionEntity companion, BlockPos target, Direction direction, VerticalRetryEdgeSide preferredEdgeSide) {
        if (companion == null || target == null || direction == null || preferredEdgeSide == null || preferredEdgeSide == VerticalRetryEdgeSide.NONE) {
            return 0;
        }
        int count = 0;
        BlockPos side = target.offset(direction);
        if (isWalkableGatherStandPoint(companion, side)
            && classifyVerticalRetryEdgeSide(companion.getBlockY(), target.getY(), side.getY()) == preferredEdgeSide) {
            count++;
        }
        BlockPos sideUp = side.up();
        if (!sideUp.equals(side)
            && isWalkableGatherStandPoint(companion, sideUp)
            && classifyVerticalRetryEdgeSide(companion.getBlockY(), target.getY(), sideUp.getY()) == preferredEdgeSide) {
            count++;
        }
        return count;
    }

    private int recentHeightBandContinuityStreak(CompanionEntity companion) {
        if (companion == null
            || this.currentTarget == null
            || this.activeHorizontalFaceDirection == null
            || this.activeVerticalRetryEdgeSide == VerticalRetryEdgeSide.NONE
            || this.recentHeightBandContinuityTarget == null
            || this.recentHeightBandContinuityDirection == null
            || this.recentHeightBandContinuityEdgeSide == VerticalRetryEdgeSide.NONE) {
            return 0;
        }
        if (!this.currentTarget.equals(this.recentHeightBandContinuityTarget)
            || this.activeHorizontalFaceDirection != this.recentHeightBandContinuityDirection
            || this.activeVerticalRetryEdgeSide != this.recentHeightBandContinuityEdgeSide) {
            return 0;
        }
        long age = companion.getWorld().getTime() - this.recentHeightBandContinuityTick;
        if (age < 0L || age > 5L) {
            return 0;
        }
        return this.recentHeightBandContinuityStreak;
    }


    private Direction recentLocalProgressDirection(BlockPos target) {
        if (target == null || this.lastSearchProgressPos == null || this.lastSearchProgressTick == 0L) {
            return null;
        }
        return classifyHorizontalFaceDirection(target, this.lastSearchProgressPos);
    }


    private int estimateVerifiedSameFaceHarvestDepth(CompanionEntity companion, BlockPos target) {
        if (companion == null || target == null || this.activeHorizontalFaceDirection == null) {
            return 1;
        }
        int depth = 1;
        if (countDirectionalStandOptions(companion, target, this.activeHorizontalFaceDirection) >= 2) {
            depth++;
        }
        if (countDirectionalStandOptionsOnHeightBand(companion, target, this.activeHorizontalFaceDirection, this.activeVerticalRetryEdgeSide) >= 1) {
            depth++;
        }
        return depth;
    }

    private void rememberVerifiedSameFaceHarvest(CompanionEntity companion, int verifiedHarvestDepth) {
        if (companion == null || this.activeHorizontalFaceDirection == null) {
            return;
        }
        long now = companion.getWorld().getTime();
        if (this.activeHorizontalFaceDirection == this.recentVerifiedSameFaceHarvestDirection
            && now - this.recentVerifiedSameFaceHarvestTick >= 0L
            && now - this.recentVerifiedSameFaceHarvestTick <= 40L) {
            this.recentVerifiedSameFaceHarvestStreak = Math.min(this.recentVerifiedSameFaceHarvestStreak + 1, 3);
        } else {
            this.recentVerifiedSameFaceHarvestStreak = 1;
        }
        this.recentVerifiedSameFaceHarvestDirection = this.activeHorizontalFaceDirection;
        this.recentVerifiedSameFaceHarvestDepth = Math.max(1, verifiedHarvestDepth);
        if (this.recentVerifiedSameFaceHarvestStreak == 1) {
            this.recentVerifiedSameFaceMaterialGain = 0;
        }
        this.recentVerifiedSameFaceHarvestTick = now;
    }

    private void rememberVerifiedSameFaceMaterialGain(CompanionEntity companion, int gainedUnits) {
        if (companion == null || gainedUnits <= 0 || this.recentVerifiedSameFaceHarvestDirection == null) {
            return;
        }
        long now = companion.getWorld().getTime();
        if (now - this.recentVerifiedSameFaceHarvestTick < 0L || now - this.recentVerifiedSameFaceHarvestTick > 40L) {
            return;
        }
        this.recentVerifiedSameFaceMaterialGain = Math.min(this.recentVerifiedSameFaceMaterialGain + gainedUnits, 6);
        this.recentVerifiedSameFaceHarvestTick = now;
    }

    private static Direction classifyHorizontalFaceDirection(BlockPos target, BlockPos candidatePos) {
        if (target == null || candidatePos == null) {
            return null;
        }
        int dx = candidatePos.getX() - target.getX();
        int dz = candidatePos.getZ() - target.getZ();
        if (Math.abs(dx) > Math.abs(dz)) {
            return dx > 0 ? Direction.EAST : dx < 0 ? Direction.WEST : null;
        }
        if (Math.abs(dz) > 0) {
            return dz > 0 ? Direction.SOUTH : Direction.NORTH;
        }
        return null;
    }

    private static Direction ownerFacingHorizontalDirection(CompanionEntity companion, Vec3d targetCenter) {
        if (companion == null || targetCenter == null || companion.getOwnerPlayer() == null) {
            return null;
        }
        return facingHorizontalDirection(targetCenter, companion.getOwnerPlayer().getPos());
    }

    private static Direction anchorFacingHorizontalDirection(Vec3d targetCenter, BlockPos anchor) {
        if (targetCenter == null || anchor == null) {
            return null;
        }
        return facingHorizontalDirection(targetCenter, Vec3d.ofCenter(anchor));
    }

    private static Direction facingHorizontalDirection(Vec3d targetCenter, Vec3d point) {
        if (targetCenter == null || point == null) {
            return null;
        }
        Vec3d offset = point.subtract(targetCenter);
        if (Math.abs(offset.x) > Math.abs(offset.z)) {
            return offset.x > 0.0D ? Direction.EAST : offset.x < 0.0D ? Direction.WEST : null;
        }
        if (Math.abs(offset.z) > 0.0D) {
            return offset.z > 0.0D ? Direction.SOUTH : Direction.NORTH;
        }
        return null;
    }

    private static boolean isVerticalSideCandidate(int companionY, int targetY, int candidateY) {
        return shouldPreferVerticalLocalReposition(companionY, targetY)
            && classifyVerticalRetryStyle(companionY, targetY, candidateY) != VerticalRetryStyle.NONE;
    }

    private double recentHorizontalFaceReopenBias(boolean verticalSideCandidate, Direction candidateDirection, long currentTick) {
        return recentHorizontalFaceReopenBias(
            verticalSideCandidate,
            candidateDirection,
            this.recentHorizontalFaceDirection,
            currentTick - this.recentHorizontalFaceReopenTick
        );
    }

    private double failedHorizontalFaceDirectionPenalty(BlockPos target, Direction candidateDirection, long currentTick) {
        return failedHorizontalFaceDirectionPenalty(
            target != null && target.equals(this.cooledHorizontalFaceTarget),
            candidateDirection,
            this.cooledHorizontalFaceDirection,
            currentTick - this.cooledHorizontalFaceTick
        );
    }

    private static double failedHorizontalFaceDirectionPenalty(boolean sameTarget, Direction candidateDirection, Direction cooledDirection, long cooledTicksAgo) {
        if (!sameTarget || candidateDirection == null || cooledDirection == null) {
            return 0.0D;
        }
        if (candidateDirection != cooledDirection) {
            return 0.0D;
        }
        if (cooledTicksAgo < 0L || cooledTicksAgo > LOCAL_VERTICAL_RETRY_STYLE_COOLDOWN_TICKS) {
            return 0.0D;
        }
        return -0.2D;
    }

    private double alternateReopenedFacePriorityBias(BlockPos target, boolean verticalSideCandidate, Direction candidateDirection, long currentTick) {
        return alternateReopenedFacePriorityBias(
            target != null && target.equals(this.cooledHorizontalFaceTarget),
            verticalSideCandidate,
            candidateDirection,
            this.recentHorizontalFaceDirection,
            this.cooledHorizontalFaceDirection,
            currentTick - this.recentHorizontalFaceReopenTick,
            currentTick - this.cooledHorizontalFaceTick,
            alternateHorizontalFaceFailureCount(target, candidateDirection, currentTick)
        );
    }

    private int alternateHorizontalFaceFailureCount(BlockPos target, Direction candidateDirection, long currentTick) {
        if (target == null || candidateDirection == null || this.alternateHorizontalFaceFailureTarget == null || this.alternateHorizontalFaceFailureDirection == null) {
            return 0;
        }
        if (!target.equals(this.alternateHorizontalFaceFailureTarget)
            || candidateDirection != this.alternateHorizontalFaceFailureDirection
            || currentTick - this.alternateHorizontalFaceFailureTick < 0L
            || currentTick - this.alternateHorizontalFaceFailureTick > LOCAL_VERTICAL_RETRY_STYLE_COOLDOWN_TICKS) {
            return 0;
        }
        return this.alternateHorizontalFaceFailureCount;
    }

    private static double alternateReopenedFacePriorityBias(
        boolean sameTarget,
        boolean verticalSideCandidate,
        Direction candidateDirection,
        Direction reopenedDirection,
        Direction cooledDirection,
        long reopenedTicksAgo,
        long cooledTicksAgo,
        int failureCount
    ) {
        if (!sameTarget || !verticalSideCandidate || candidateDirection == null || reopenedDirection == null || cooledDirection == null) {
            return 0.0D;
        }
        if (candidateDirection != reopenedDirection || candidateDirection == cooledDirection) {
            return 0.0D;
        }
        if (reopenedTicksAgo < 0L || reopenedTicksAgo > LOCAL_VERTICAL_RETRY_STYLE_COOLDOWN_TICKS) {
            return 0.0D;
        }
        if (cooledTicksAgo < 0L || cooledTicksAgo > LOCAL_VERTICAL_RETRY_STYLE_COOLDOWN_TICKS) {
            return 0.0D;
        }
        return Math.max(0.0D, 0.15D - (0.05D * failureCount));
    }

    private static double recentHorizontalFaceReopenBias(boolean verticalSideCandidate, Direction candidateDirection, Direction reopenedDirection, long reopenedTicksAgo) {
        if (!verticalSideCandidate || candidateDirection == null || reopenedDirection == null) {
            return 0.0D;
        }
        if (candidateDirection != reopenedDirection) {
            return 0.0D;
        }
        if (reopenedTicksAgo < 0L || reopenedTicksAgo > LOCAL_VERTICAL_RETRY_STYLE_COOLDOWN_TICKS) {
            return 0.0D;
        }
        return 0.2D;
    }

    private static VerticalRetryFailureCause classifyVerticalRetryFailureCause(boolean navigationIdle) {
        return navigationIdle ? VerticalRetryFailureCause.PATH_OBSTRUCTED : VerticalRetryFailureCause.BODY_AWKWARD;
    }

    private static VerticalRetryEdgeSide classifyVerticalRetryEdgeSide(int companionY, int targetY, int candidateY) {
        if (!shouldPreferVerticalLocalReposition(companionY, targetY)) {
            return VerticalRetryEdgeSide.NONE;
        }
        if (targetY > companionY) {
            return candidateY >= targetY ? VerticalRetryEdgeSide.HIGH_SIDE : VerticalRetryEdgeSide.LOW_SIDE;
        }
        return candidateY <= targetY ? VerticalRetryEdgeSide.LOW_SIDE : VerticalRetryEdgeSide.HIGH_SIDE;
    }

    private static double verticalRetryStyleCooldownPenalty(
        VerticalRetryStyle retryStyle,
        VerticalRetryStyle cooledStyle,
        VerticalRetryFailureCause retryFailureCause,
        VerticalRetryFailureCause cooledFailureCause,
        VerticalRetryEdgeSide retryEdgeSide,
        VerticalRetryEdgeSide cooledEdgeSide,
        long cooledTicksAgo
    ) {
        if (retryStyle == VerticalRetryStyle.NONE || cooledStyle == VerticalRetryStyle.NONE || retryStyle != cooledStyle) {
            return 0.0D;
        }
        if (cooledTicksAgo < 0L || cooledTicksAgo > LOCAL_VERTICAL_RETRY_STYLE_COOLDOWN_TICKS) {
            return 0.0D;
        }
        if (retryFailureCause != VerticalRetryFailureCause.NONE
            && cooledFailureCause != VerticalRetryFailureCause.NONE
            && retryFailureCause != cooledFailureCause) {
            return 0.0D;
        }
        if (retryEdgeSide != VerticalRetryEdgeSide.NONE
            && cooledEdgeSide != VerticalRetryEdgeSide.NONE
            && retryEdgeSide != cooledEdgeSide) {
            return 0.0D;
        }
        return cooledFailureCause == VerticalRetryFailureCause.PATH_OBSTRUCTED ? -0.45D : -0.7D;
    }

    private static double recentHarvestEdgeNeighborhoodBias(
        VerticalRetryEdgeSide retryEdgeSide,
        VerticalRetryEdgeSide verifiedEdgeSide,
        int failureCount,
        long verifiedTicksAgo
    ) {
        if (retryEdgeSide == VerticalRetryEdgeSide.NONE || verifiedEdgeSide == VerticalRetryEdgeSide.NONE) {
            return 0.0D;
        }
        if (verifiedTicksAgo < 0L || verifiedTicksAgo > LOCAL_VERTICAL_RETRY_STYLE_COOLDOWN_TICKS) {
            return 0.0D;
        }
        if (retryEdgeSide != verifiedEdgeSide) {
            return 0.0D;
        }
        return Math.max(0.0D, 0.35D - (0.12D * Math.max(0, failureCount)));
    }

    private static double verticalLocalRepositionBias(int companionY, int targetY, int candidateY) {
        if (!shouldPreferVerticalLocalReposition(companionY, targetY) || Math.abs(candidateY - targetY) > 1) {
            return 0.0D;
        }
        if (targetY > companionY) {
            return candidateY >= targetY ? 0.9D : 0.45D;
        }
        return candidateY <= targetY ? 0.85D : 0.35D;
    }

    private boolean isWalkableGatherStandPoint(CompanionEntity companion, BlockPos candidate) {
        var world = companion.getWorld();
        var feet = world.getBlockState(candidate);
        var head = world.getBlockState(candidate.up());
        var ground = world.getBlockState(candidate.down());
        return !feet.blocksMovement() && !head.blocksMovement() && ground.blocksMovement();
    }

    private void trackSearchProgress(CompanionEntity companion) {
        double progressDistanceSq = searchProgressDistanceSq(companion);
        if (hasSearchProgress(companion)) {
            restoreRecentHarvestEdgeNeighborhoodConfidence(companion, progressDistanceSq);
            resetSearchProgressTracker(companion);
        }
    }

    private boolean hasSearchProgress(CompanionEntity companion) {
        return searchProgressDistanceSq(companion) >= 4.0D;
    }

    private long searchStalledTicks(CompanionEntity companion) {
        long currentTick = companion.getWorld().getTime();
        return this.lastSearchProgressTick <= 0L ? 0L : Math.max(0L, currentTick - this.lastSearchProgressTick);
    }

    private void resetSearchProgressTracker(CompanionEntity companion) {
        this.lastSearchProgressPos = companion.getBlockPos().toImmutable();
        this.lastSearchProgressTick = companion.getWorld().getTime();
    }

    private void clearSearchState() {
        this.currentSearchAnchor = null;
        this.lastSearchProgressPos = null;
        this.lastSearchProgressTick = 0L;
        this.lastLocalRepositionTick = 0L;
        this.activeVerticalRetryStyle = VerticalRetryStyle.NONE;
        this.activeVerticalRetryEdgeSide = VerticalRetryEdgeSide.NONE;
        this.cooledVerticalRetryFailureCause = VerticalRetryFailureCause.NONE;
        this.cooledVerticalRetryEdgeSide = VerticalRetryEdgeSide.NONE;
        this.cooledVerticalRetryStyle = VerticalRetryStyle.NONE;
        this.lastVerifiedHarvestEdgeSide = VerticalRetryEdgeSide.NONE;
        this.lastVerifiedHarvestEdgeFailureCount = 0;
        this.lastObservedHorizontalFaceTarget = null;
        this.lastObservedHorizontalFaceCount = 0;
        this.lastObservedHorizontalFaceMask = 0;
        this.recentHorizontalFaceDirection = null;
        this.recentHorizontalFaceReopenTick = 0L;
        this.recentVerifiedSameFaceHarvestDirection = null;
        this.recentVerifiedSameFaceHarvestDepth = 0;
        this.recentVerifiedSameFaceHarvestStreak = 0;
        this.recentVerifiedSameFaceMaterialGain = 0;
        this.recentVerifiedSameFaceHarvestTick = 0L;
        this.lastVerifiedRequestedCarryCount = 0;
        this.lastVerifiedGatherCarryCount = 0;
        this.cooledHorizontalFaceTarget = null;
        this.cooledHorizontalFaceDirection = null;
        this.cooledHorizontalFaceTick = 0L;
        this.alternateHorizontalFaceFailureTarget = null;
        this.alternateHorizontalFaceFailureDirection = null;
        this.alternateHorizontalFaceFailureCount = 0;
        this.alternateHorizontalFaceFailureTick = 0L;
        this.recentHeightBandContinuityTarget = null;
        this.recentHeightBandContinuityDirection = null;
        this.recentHeightBandContinuityEdgeSide = VerticalRetryEdgeSide.NONE;
        this.recentHeightBandContinuityStreak = 0;
        this.recentHeightBandContinuityTick = 0L;
        this.lastVerifiedHarvestEdgeTick = 0L;
        this.cooledVerticalRetryStyleTick = 0L;
        this.lastVerifiedGatherOrigin = null;
        this.localFrontier.clear();
        this.reopenedLocalCandidates.clear();
        this.blockedLocalCandidates.clear();
    }

    static boolean shouldApproachSearchAnchorForTest(double distanceSq) {
        return shouldApproachSearchAnchor(distanceSq);
    }

    static boolean shouldRetargetAfterSearchStallForTest(long stalledTicks, boolean navigationIdle) {
        return shouldRetargetAfterSearchStall(stalledTicks, navigationIdle);
    }

    static boolean shouldAttemptLocalFrontierRepositionForTest(double distanceSq, long stalledTicks, long ticksSinceLastReposition) {
        return shouldAttemptLocalFrontierReposition(distanceSq, stalledTicks, ticksSinceLastReposition, true);
    }

    static boolean shouldAttemptLocalFrontierRepositionForTest(double distanceSq, long stalledTicks, long ticksSinceLastReposition, boolean hasExposedFace) {
        return shouldAttemptLocalFrontierReposition(distanceSq, stalledTicks, ticksSinceLastReposition, hasExposedFace);
    }

    private boolean shouldApproachSearchAnchor(CompanionEntity companion, BlockPos searchAnchor) {
        if (searchAnchor == null) {
            return false;
        }
        return shouldApproachSearchAnchor(companion.squaredDistanceTo(searchAnchor.getX() + 0.5D, searchAnchor.getY(), searchAnchor.getZ() + 0.5D));
    }

    private static boolean shouldApproachSearchAnchor(double distanceSq) {
        return distanceSq > SEARCH_ANCHOR_ARRIVAL_DISTANCE_SQ;
    }

    private static boolean shouldRetargetAfterSearchStall(long stalledTicks, boolean navigationIdle) {
        return stalledTicks >= (navigationIdle ? SEARCH_IDLE_STALL_TICKS : SEARCH_ACTIVE_STALL_TICKS);
    }

    private static boolean shouldAttemptLocalFrontierReposition(double distanceSq, long stalledTicks, long ticksSinceLastReposition, boolean hasExposedFace) {
        return hasExposedFace
            && distanceSq <= LOCAL_REPOSITION_RANGE * LOCAL_REPOSITION_RANGE
            && stalledTicks >= LOCAL_REPOSITION_STALL_TICKS
            && ticksSinceLastReposition >= LOCAL_REPOSITION_COOLDOWN_TICKS;
    }

    private static boolean shouldKeepBlockedLocalCandidate(long blockedAtTick, long currentTick) {
        return currentTick >= blockedAtTick && currentTick - blockedAtTick <= LOCAL_BLOCKED_CANDIDATE_COOLDOWN_TICKS;
    }

    private static boolean shouldRequeueBlockedLocalCandidate(BlockPos blockedFrom, BlockPos currentPos) {
        if (blockedFrom == null || currentPos == null) {
            return false;
        }
        return currentPos.getSquaredDistance(blockedFrom) >= LOCAL_BLOCKED_REQUEUE_DISTANCE_SQ;
    }

    private String normalizeResourceQuery(String query) {
        String normalized = query == null ? "" : query.toLowerCase(Locale.ROOT).trim();
        if (normalized.contains("drop")) {
            return "dropped_items";
        }
        if (normalized.contains("wood") || normalized.contains("log")) {
            return "wood";
        }
        if (normalized.contains("coal")) {
            return "coal";
        }
        if (normalized.contains("stone") || normalized.contains("cobble")) {
            return "stone";
        }
        if (normalized.contains("dirt")) {
            return "dirt";
        }
        if (normalized.contains("sand")) {
            return "sand";
        }
        if (normalized.contains("food") || normalized.contains("wheat") || normalized.contains("carrot") || normalized.contains("potato") || normalized.contains("beetroot")) {
            return "food";
        }
        if (normalized.contains("utility") || normalized.contains("crafting") || normalized.contains("furnace") || normalized.contains("chest") || normalized.contains("barrel")) {
            return "utility";
        }
        return normalized;
    }

    private static boolean isDropPickupQuery(String query) {
        return "dropped_items".equals(query) || "drops".equals(query);
    }

    private boolean matchesResource(String query, BlockState state) {
        return switch (query) {
            case "wood" -> state.isIn(BlockTags.LOGS);
            case "coal" -> state.isOf(Blocks.COAL_ORE) || state.isOf(Blocks.DEEPSLATE_COAL_ORE);
            case "stone" -> state.isOf(Blocks.STONE) || state.isOf(Blocks.COBBLESTONE);
            case "dirt" -> state.isOf(Blocks.DIRT) || state.isOf(Blocks.GRASS_BLOCK) || state.isOf(Blocks.COARSE_DIRT);
            case "sand" -> state.isOf(Blocks.SAND) || state.isOf(Blocks.RED_SAND);
            case "utility" -> state.isOf(Blocks.CRAFTING_TABLE) || state.isOf(Blocks.FURNACE) || state.isOf(Blocks.CHEST) || state.isOf(Blocks.BARREL);
            case "food" -> state.isOf(Blocks.WHEAT) || state.isOf(Blocks.CARROTS) || state.isOf(Blocks.POTATOES) || state.isOf(Blocks.BEETROOTS);
            default -> false;
        };
    }

    private boolean canHarvest(CompanionEntity companion, BlockState state) {
        if (isCropState(state)) {
            return isMatureCropState(state);
        }
        String requiredTool = requiredToolForState(state);
        if (requiredTool.isBlank()) {
            return true;
        }
        return isHeldToolSuitable(companion.getMainHandStack().getItem(), requiredTool);
    }

    private void ensureRequiredToolEquipped(CompanionEntity companion, String query) {
        String requiredTool = requiredToolForResourceQuery(query);
        if (requiredTool.isBlank() || isHeldToolSuitable(companion.getMainHandStack().getItem(), requiredTool)) {
            return;
        }
        if (!this.inventoryController.hasMatchingEquipment(requiredTool)) {
            return;
        }
        this.inventoryController.extractEquipment(requiredTool).ifPresent(equipped -> {
            ItemStack current = companion.getMainHandStack().copy();
            if (!current.isEmpty()) {
                this.inventoryController.add(current);
            }
            companion.equipStack(EquipmentSlot.MAINHAND, equipped.stack());
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:equip-" + requiredTool);
            AiCompanionMod.LOGGER.info("Gather dispatch: auto-equipped tool={} for query={}", requiredTool, query);
        });
    }

    static String requiredToolForResourceQuery(String query) {
        if (query == null) {
            return "";
        }
        return switch (query) {
            case "wood" -> "axe";
            case "coal", "stone", "utility" -> "pickaxe";
            case "dirt", "sand" -> "shovel";
            default -> "";
        };
    }

    static List<String> gatherPoiKindsForQueryForTest(String query) {
        return gatherPoiKindsForQuery(query);
    }

    private static List<String> gatherPoiKindsForQuery(String query) {
        if (query == null) {
            return List.of();
        }
        return switch (query) {
            case "food" -> List.of("farm");
            case "utility" -> List.of("workstation", "container");
            case "coal", "stone", "dirt", "sand" -> List.of("hazard_edge");
            default -> List.of();
        };
    }

    private static String requiredToolForState(BlockState state) {
        if (state.isIn(BlockTags.LOGS)) {
            return "axe";
        }
        if (state.isOf(Blocks.COAL_ORE)
            || state.isOf(Blocks.DEEPSLATE_COAL_ORE)
            || state.isOf(Blocks.STONE)
            || state.isOf(Blocks.COBBLESTONE)
            || state.isOf(Blocks.FURNACE)) {
            return "pickaxe";
        }
        if (state.isOf(Blocks.DIRT)
            || state.isOf(Blocks.GRASS_BLOCK)
            || state.isOf(Blocks.COARSE_DIRT)
            || state.isOf(Blocks.SAND)
            || state.isOf(Blocks.RED_SAND)) {
            return "shovel";
        }
        return "";
    }

    static boolean isHeldToolSuitable(Item heldItem, String requiredTool) {
        if (heldItem == null) {
            return requiredTool == null || requiredTool.isBlank();
        }
        if (heldItem == Items.WOODEN_PICKAXE || heldItem == Items.STONE_PICKAXE || heldItem == Items.IRON_PICKAXE || heldItem == Items.GOLDEN_PICKAXE || heldItem == Items.DIAMOND_PICKAXE || heldItem == Items.NETHERITE_PICKAXE) {
            return isHeldToolNameSuitable("pickaxe", requiredTool);
        }
        if (heldItem == Items.WOODEN_AXE || heldItem == Items.STONE_AXE || heldItem == Items.IRON_AXE || heldItem == Items.GOLDEN_AXE || heldItem == Items.DIAMOND_AXE || heldItem == Items.NETHERITE_AXE) {
            return isHeldToolNameSuitable("axe", requiredTool);
        }
        if (heldItem == Items.WOODEN_SHOVEL || heldItem == Items.STONE_SHOVEL || heldItem == Items.IRON_SHOVEL || heldItem == Items.GOLDEN_SHOVEL || heldItem == Items.DIAMOND_SHOVEL || heldItem == Items.NETHERITE_SHOVEL) {
            return isHeldToolNameSuitable("shovel", requiredTool);
        }
        return isHeldToolNameSuitable("", requiredTool);
    }

    static boolean isHeldToolNameSuitable(String heldToolName, String requiredTool) {
        if (requiredTool == null || requiredTool.isBlank()) {
            return true;
        }
        return requiredTool.equals(heldToolName == null ? "" : heldToolName);
    }

    // ── Progressive mining system (CRITICAL 1) ──────────────────────────

    /**
     * Calculates block-breaking delta per tick for the companion.
     * Mirrors the vanilla PlayerEntity.calcBlockBreakingDelta formula:
     *   speed / hardness / (canHarvest ? 30 : 100)
     * where speed is determined by the held tool's mining speed for the block.
     */
    private static float calcMiningDelta(CompanionEntity companion, BlockState state, ServerWorld world, BlockPos pos) {
        float hardness = state.getHardness(world, pos);
        if (hardness < 0.0F) {
            // Unbreakable block (e.g. bedrock)
            return 0.0F;
        }
        if (hardness == 0.0F) {
            // Instant break
            return 1.0F;
        }
        ItemStack tool = companion.getMainHandStack();
        float speed = tool.isEmpty() ? 1.0F : tool.getMiningSpeedMultiplier(state);
        boolean canHarvest = !state.isToolRequired() || (!tool.isEmpty() && tool.isSuitableFor(state));
        return speed / hardness / (canHarvest ? 30.0F : 100.0F);
    }

    private void startProgressiveMining(CompanionEntity companion, BlockPos pos, String query) {
        if (this.miningTargetPos != null && !this.miningTargetPos.equals(pos)) {
            cancelProgressiveMining(companion);
        }
        this.miningTargetPos = pos;
        this.miningProgress = 0.0F;
        this.miningQuery = query;
        refreshMiningSurfaceStatus(companion);
    }

    private void cancelProgressiveMining(CompanionEntity companion) {
        if (this.miningTargetPos != null && companion.getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.setBlockBreakingInfo(companion.getId(), this.miningTargetPos, -1);
        }
        this.miningTargetPos = null;
        this.miningProgress = 0.0F;
        this.miningQuery = "";
        refreshMiningSurfaceStatus(companion);
    }

    public boolean isProgressiveMining() {
        return this.miningTargetPos != null;
    }

    public void startProgressiveMiningFromAgent(CompanionEntity companion, BlockPos pos) {
        startProgressiveMining(companion, pos, "agent");
    }

    private boolean tickProgressiveMining(CompanionEntity companion) {
        if (this.miningTargetPos == null) {
            return false;
        }
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            cancelProgressiveMining(companion);
            return false;
        }
        BlockPos pos = this.miningTargetPos;
        BlockState state = serverWorld.getBlockState(pos);
        if (state.isAir()) {
            cancelProgressiveMining(companion);
            return false;
        }
        if (!hasDirectBlockInteraction(companion, pos)) {
            navigateToCachedOrDirect(companion, pos, 1.0D, "gather_mine");
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:reposition:line_of_sight");
            return true;
        }

        float delta = calcMiningDelta(companion, state, serverWorld, pos);
        this.miningProgress += delta;
        companion.swingHand(Hand.MAIN_HAND);

        int crackStage = (int) (this.miningProgress * 10.0F) - 1;
        serverWorld.setBlockBreakingInfo(companion.getId(), pos, Math.min(crackStage, 9));

        if (this.miningProgress >= 1.0F) {
            // Mining complete - collect drops into inventory instead of dropping to ground
            String query = this.miningQuery;
            int verifiedSameFaceHarvestDepth = estimateVerifiedSameFaceHarvestDepth(companion, pos);

            List<ItemStack> drops = net.minecraft.block.Block.getDroppedStacks(state, serverWorld, pos, serverWorld.getBlockEntity(pos), companion, companion.getMainHandStack());
            serverWorld.setBlockBreakingInfo(companion.getId(), pos, -1);
            serverWorld.breakBlock(pos, false, companion);

            for (ItemStack drop : drops) {
                this.inventoryController.add(drop);
            }

            // Tool durability (CRITICAL 2)
            ItemStack tool = companion.getMainHandStack();
            if (!tool.isEmpty() && tool.isDamageable()) {
                tool.damage(1, companion, EquipmentSlot.MAINHAND);
            }

            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Broke matching gather block for " + query,
                3,
                companion.getWorld().getTime(),
                pos
            );
            rememberVerifiedSameFaceHarvest(companion, verifiedSameFaceHarvestDepth);
            if (this.currentTask != null) {
                rememberLocalFrontier(companion, this.currentTask, pos);
            }
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:harvest");
            AiCompanionMod.LOGGER.info("Gather result: broke matching block query={} at={}", query, formatPos(pos));
            this.miningTargetPos = null;
            this.miningProgress = 0.0F;
            this.miningQuery = "";
            refreshMiningSurfaceStatus(companion);
            reportOwner(companion, "gather.picked_up", "주웠어: {item}", Map.of("item", query));
        }
        return true;
    }

    private void refreshMiningSurfaceStatus(CompanionEntity companion) {
        String query = resolveMiningSurfaceQuery(companion);
        int reservePickaxes = Math.max(0, this.inventoryController.countMatchingTarget("pickaxe") - (holdsMiningTool(companion) ? 1 : 0));
        int miningUtilityStock = this.inventoryController.countMatchingTarget("ladder")
            + this.inventoryController.countMatchingTarget("scaffolding")
            + this.inventoryController.countMatchingTarget("bucket")
            + this.inventoryController.countMatchingTarget("water_bucket")
            + this.inventoryController.countMatchingTarget("shovel")
            + (hasMiningSupportBlocks() ? 1 : 0);
        this.lastMiningToolStatus = this.miningToolDurabilityTracker.plan(
            companion == null ? ItemStack.EMPTY : companion.getMainHandStack(),
            query,
            reservePickaxes
        ).statusCode();
        boolean inNether = companion != null
            && companion.getWorld() != null
            && "the_nether".equals(companion.getWorld().getRegistryKey().getValue().getPath());
        MiningDepthController.DepthPlan depthPlan = this.miningDepthController.plan(query, inNether);
        this.lastMiningDepthStatus = depthPlan.statusCode();

        BlockPos focus = resolveMiningSurfaceFocus(companion, query);
        int torchStock = this.inventoryController.countMatchingTarget("torch") + this.inventoryController.countMatchingTarget("lantern");
        ServerWorld serverWorld = companion != null && companion.getWorld() instanceof ServerWorld world ? world : null;
        if (focus == null || serverWorld == null) {
            this.lastMiningVeinStatus = this.miningVeinFollower.analyze(null, List.of()).statusCode();
            this.lastMiningTorchStatus = this.miningTorchPlacer.plan(0, torchStock, shouldUseDeepMiningSpacing(depthPlan, null)).statusCode();
            this.lastMiningSafetyStatus = this.miningSafetyChecker.assess(false, false, false, 0).statusCode();
            this.lastMiningOreStatus = "gather:mining:ore:matches=0:exposed=0:nearest=-:query=none";
            this.lastMiningStripMineStatus = this.miningStripMineController.plan(query, depthPlan.targetY(), depthPlan.targetY(), 0).statusCode();
            this.lastMiningBranchStatus = this.miningBranchMineController.plan(query, 0, 0, this.inventoryController.isInventoryPressured()).statusCode();
            this.lastMiningCaveStatus = this.miningCaveExplorer.plan(0, false, false, inNether).statusCode();
            this.lastMiningReturnStatus = this.miningReturnPathTracker.plan(
                companion == null ? null : companion.getBlockPos(),
                resolveMiningReturnAnchor(companion),
                this.inventoryController.isInventoryPressured(),
                false
            ).statusCode();
            this.lastMiningInventoryStatus = this.miningInventoryManager.plan(
                this.inventoryController.estimatedFreeCapacity(),
                this.inventoryController.countMatchingTarget("cobblestone"),
                this.inventoryController.countMatchingTarget("dirt"),
                this.inventoryController.countMatchingTarget("gravel"),
                this.inventoryController.rareMaterialCount(),
                this.inventoryController.isInventoryPressured()
            ).statusCode();
            this.lastMiningLavaStatus = this.miningLavaAvoidance.plan(
                false,
                this.inventoryController.countMatchingTarget("water_bucket") > 0,
                hasMiningSupportBlocks(),
                inNether
            ).statusCode();
            this.lastMiningGravelStatus = this.miningGravelHandler.plan(
                false,
                this.inventoryController.countMatchingTarget("shovel") > 0,
                hasMiningSupportBlocks()
            ).statusCode();
            this.lastMiningWaterStatus = this.miningWaterHandler.plan(
                false,
                this.inventoryController.countMatchingTarget("bucket") + this.inventoryController.countMatchingTarget("water_bucket") > 0,
                hasMiningSupportBlocks()
            ).statusCode();
            this.lastMiningXpStatus = this.miningXpTracker.plan(
                0,
                this.inventoryController.countMatchingTarget("experience_bottle"),
                companion != null && companion.getOwnerPlayer() != null ? companion.getOwnerPlayer().experienceLevel : 0,
                this.inventoryController.isInventoryPressured()
            ).statusCode();
            this.lastMiningEfficiencyStatus = this.miningEfficiencyAnalyzer.analyze(
                0,
                0,
                this.lastMiningToolStatus.contains(":replace=true"),
                this.inventoryController.isInventoryPressured()
            ).statusCode();
            this.lastMiningFortuneStatus = this.miningFortuneOptimizer.plan(query, 0, 0).statusCode();
            this.lastMiningSilkTouchStatus = this.miningSilkTouchDecider.decide(
                query,
                this.inventoryController.isInventoryPressured(),
                this.inventoryController.rareMaterialCount()
            ).statusCode();
            this.lastMiningResourceEstimateStatus = this.miningResourceEstimator.estimate(query, 0, 0, 0).statusCode();
            this.lastMiningDangerZoneStatus = this.miningDangerZoneMapper.map(0, false, false, false, false).statusCode();
            this.lastMiningChunkStatus = this.miningChunkScanner.scan(null, null, query).statusCode();
            this.lastMiningProgressStatus = this.miningProgressReporter.report(query, this.miningProgress, 0, "low").statusCode();
            this.lastMiningAutoSmeltStatus = this.miningAutoSmeltController.plan(
                query,
                estimateRawOreInventory(query),
                estimateFuelInventory(),
                this.inventoryController.isInventoryPressured()
            ).statusCode();
            this.lastMiningNetheriteStatus = this.miningNetheriteExtractor.plan(query, inNether, depthPlan.targetY(), 0, "low").statusCode();
            this.lastMiningDiamondStatus = this.miningDiamondOptimizer.plan(query, depthPlan.targetY(), 0, false, false).statusCode();
            refreshAdvancedMiningStatuses(query, depthPlan.targetY(), 0, 0, 0, false, false, false, false, inNether, miningUtilityStock);
            return;
        }

        List<BlockPos> veinCandidates = collectMiningVeinCandidates(serverWorld, focus, query);
        this.lastMiningVeinStatus = this.miningVeinFollower.analyze(focus, veinCandidates).statusCode();
        int corridorLength = estimateMiningCorridorLength(companion, focus, depthPlan.targetY());
        this.lastMiningTorchStatus = this.miningTorchPlacer.plan(
            corridorLength,
            torchStock,
            shouldUseDeepMiningSpacing(depthPlan, focus)
        ).statusCode();
        MiningHazardSnapshot hazardSnapshot = scanMiningHazards(serverWorld, focus);
        boolean caveOpen = hasNearbyCaveOpening(serverWorld, focus);
        this.lastMiningSafetyStatus = this.miningSafetyChecker.assess(
            hazardSnapshot.lavaRisk(),
            hazardSnapshot.gravelRisk(),
            hazardSnapshot.waterRisk(),
            hazardSnapshot.nearbyHazards()
        ).statusCode();
        MiningOreDetector.OreScan oreScan = this.miningOreDetector.scan(serverWorld, focus, query, 4);
        this.lastMiningOreStatus = oreScan.statusCode();
        this.lastMiningStripMineStatus = this.miningStripMineController.plan(
            query,
            focus.getY(),
            depthPlan.targetY(),
            oreScan.matches()
        ).statusCode();
        this.lastMiningBranchStatus = this.miningBranchMineController.plan(
            query,
            corridorLength,
            oreScan.matches(),
            this.inventoryController.isInventoryPressured()
        ).statusCode();
        this.lastMiningCaveStatus = this.miningCaveExplorer.plan(
            oreScan.exposedMatches(),
            caveOpen,
            containsRiskToken(this.lastMiningSafetyStatus),
            inNether
        ).statusCode();
        this.lastMiningReturnStatus = this.miningReturnPathTracker.plan(
            companion.getBlockPos(),
            resolveMiningReturnAnchor(companion),
            this.inventoryController.isInventoryPressured(),
            containsRiskToken(this.lastMiningSafetyStatus)
        ).statusCode();
        this.lastMiningInventoryStatus = this.miningInventoryManager.plan(
            this.inventoryController.estimatedFreeCapacity(),
            this.inventoryController.countMatchingTarget("cobblestone"),
            this.inventoryController.countMatchingTarget("dirt"),
            this.inventoryController.countMatchingTarget("gravel"),
            this.inventoryController.rareMaterialCount(),
            this.inventoryController.isInventoryPressured()
        ).statusCode();
        this.lastMiningLavaStatus = this.miningLavaAvoidance.plan(
            hazardSnapshot.lavaRisk(),
            this.inventoryController.countMatchingTarget("water_bucket") > 0,
            hasMiningSupportBlocks(),
            inNether
        ).statusCode();
        this.lastMiningGravelStatus = this.miningGravelHandler.plan(
            hazardSnapshot.gravelRisk(),
            this.inventoryController.countMatchingTarget("shovel") > 0,
            hasMiningSupportBlocks()
        ).statusCode();
        this.lastMiningWaterStatus = this.miningWaterHandler.plan(
            hazardSnapshot.waterRisk(),
            this.inventoryController.countMatchingTarget("bucket") + this.inventoryController.countMatchingTarget("water_bucket") > 0,
            hasMiningSupportBlocks()
        ).statusCode();
        this.lastMiningXpStatus = this.miningXpTracker.plan(
            countNearbyExperienceOrbs(companion, serverWorld),
            this.inventoryController.countMatchingTarget("experience_bottle"),
            companion.getOwnerPlayer() == null ? 0 : companion.getOwnerPlayer().experienceLevel,
            this.inventoryController.isInventoryPressured()
        ).statusCode();
        this.lastMiningEfficiencyStatus = this.miningEfficiencyAnalyzer.analyze(
            corridorLength,
            oreScan.matches(),
            this.lastMiningToolStatus.contains(":replace=true"),
            this.inventoryController.isInventoryPressured()
        ).statusCode();
        this.lastMiningFortuneStatus = this.miningFortuneOptimizer.plan(query, oreScan.matches(), oreScan.exposedMatches()).statusCode();
        this.lastMiningSilkTouchStatus = this.miningSilkTouchDecider.decide(
            query,
            this.inventoryController.isInventoryPressured(),
            this.inventoryController.rareMaterialCount()
        ).statusCode();
        this.lastMiningResourceEstimateStatus = this.miningResourceEstimator.estimate(query, oreScan.matches(), oreScan.exposedMatches(), corridorLength).statusCode();
        this.lastMiningDangerZoneStatus = this.miningDangerZoneMapper.map(
            hazardSnapshot.nearbyHazards(),
            hazardSnapshot.lavaRisk(),
            hazardSnapshot.waterRisk(),
            hazardSnapshot.gravelRisk(),
            caveOpen
        ).statusCode();
        String dangerLevel = statusFragmentValue(this.lastMiningDangerZoneStatus, "level", "low");
        this.lastMiningChunkStatus = this.miningChunkScanner.scan(serverWorld, focus, query).statusCode();
        this.lastMiningProgressStatus = this.miningProgressReporter.report(query, this.miningProgress, oreScan.matches(), dangerLevel).statusCode();
        this.lastMiningAutoSmeltStatus = this.miningAutoSmeltController.plan(
            query,
            estimateRawOreInventory(query),
            estimateFuelInventory(),
            this.inventoryController.isInventoryPressured()
        ).statusCode();
        this.lastMiningNetheriteStatus = this.miningNetheriteExtractor.plan(query, inNether, depthPlan.targetY(), oreScan.matches(), dangerLevel).statusCode();
        this.lastMiningDiamondStatus = this.miningDiamondOptimizer.plan(
            query,
            depthPlan.targetY(),
            oreScan.matches(),
            caveOpen,
            hazardSnapshot.lavaRisk()
        ).statusCode();
        refreshAdvancedMiningStatuses(
            query,
            depthPlan.targetY(),
            corridorLength,
            oreScan.matches(),
            oreScan.exposedMatches(),
            caveOpen,
            hazardSnapshot.lavaRisk(),
            hazardSnapshot.waterRisk(),
            hazardSnapshot.gravelRisk(),
            inNether,
            miningUtilityStock
        );
    }

    private void refreshAdvancedMiningStatuses(
        String query,
        int targetY,
        int corridorLength,
        int oreMatches,
        int exposedMatches,
        boolean caveOpen,
        boolean lavaRisk,
        boolean waterRisk,
        boolean gravelRisk,
        boolean inNether,
        int stock
    ) {
        this.advancedMiningStatuses.clear();
        this.advancedMiningStatuses.put("mining_quarry", new MiningQuarryController().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_tunnel_borer", new MiningTunnelBorer().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_shaft_sinker", new MiningShaftSinker().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_crosscut", new MiningCrosscut().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_safety_ladder", new MiningSafetyLadder().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_air_ventilation", new MiningAirVentilation().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_water_drainer", new MiningWaterDrainer().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_ore_grader", new MiningOreGrader().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_gem_detector", new MiningGemDetector().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_fossil_detector", new MiningFossilDetector().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_geode_detector", new MiningGeodeDetector().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_ancient_debris", new MiningAncientDebrisFinder().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_bedrock_mapper", new MiningBedrockMapper().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_cave_mapper", new MiningCaveMapper().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_mineshaft_explorer", new MiningMineshaftExplorer().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_dungeon_explorer", new MiningDungeonExplorer().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_stronghold_finder", new MiningStrongholdFinder().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_deepslate_specialist", new MiningDeepslateSpecialist().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_copper_specialist", new MiningCopperSpecialist().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_lapis_specialist", new MiningLapisSpecialist().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_redstone_specialist", new MiningRedstoneSpecialist().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_emerald_specialist", new MiningEmeraldSpecialist().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_quartz_specialist", new MiningQuartzSpecialist().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_glowstone_specialist", new MiningGlowstoneSpecialist().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_amethyst_specialist", new MiningAmethystSpecialist().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_obsidian_specialist", new MiningObsidianSpecialist().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_sand_specialist", new MiningSandSpecialist().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_gravel_processor", new MiningGravelProcessor().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_clay_collector", new MiningClayCollector().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_ice_harvester", new MiningIceHarvester().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_prismarine_collector", new MiningPrismarineCollector().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_end_stone_collector", new MiningEndStoneCollector().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_netherrack_processor", new MiningNetherrackProcessor().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_soul_sand_collector", new MiningSoulSandCollector().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_basalt_collector", new MiningBasaltCollector().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_blackstone_collector", new MiningBlackstoneCollector().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_tuff_collector", new MiningTuffCollector().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_dripstone_collector", new MiningDripstoneCollector().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_mud_collector", new MiningMudCollector().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
        this.advancedMiningStatuses.put("mining_scaffolding", new MiningScaffoldingPlacer().plan(query, targetY, corridorLength, oreMatches, exposedMatches, caveOpen, lavaRisk, waterRisk, gravelRisk, inNether, stock));
    }

    private void refreshAdvancedGatherStatuses(CompanionEntity companion, long currentTick) {
        String query = this.currentTask == null ? primaryCarriedCategory() : firstNonBlank(this.currentTask.resourceQuery(), primaryCarriedCategory());
        String dimension = companion == null || companion.getWorld() == null ? "minecraft:overworld" : companion.getWorld().getRegistryKey().getValue().toString();
        boolean raining = companion != null && companion.getWorld() != null && companion.getWorld().isRaining();
        boolean thundering = companion != null && companion.getWorld() != null && companion.getWorld().isThundering();
        boolean danger = containsRiskToken(this.lastSystemHealthStatus) || "survival".equals(priorityFocusFromStatus(this.lastPriorityStatus));
        int freeCapacity = this.inventoryController.estimatedFreeCapacity();
        int toolStock = this.inventoryController.countMatchingTarget("axe")
            + this.inventoryController.countMatchingTarget("shears")
            + this.inventoryController.countMatchingTarget("shovel")
            + this.inventoryController.countMatchingTarget("bucket")
            + this.inventoryController.countMatchingTarget("bottle");
        int variety = this.gatheredItemCounts.size();
        this.advancedGatherStatuses.clear();
        this.advancedGatherStatuses.put("gather_priority_engine", new GatherPriorityEngine().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_route_optimizer", new GatherRouteOptimizer().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_multi_target", new GatherMultiTargetPlanner().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_time_budget", new GatherTimeBudgetManager().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_weather_awareness", new GatherWeatherAwareness().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_danger_awareness", new GatherDangerAwareness().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_tool_requirement", new GatherToolRequirement().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_drop_chance", new GatherDropChanceCalculator().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_experience", new GatherExperienceTracker().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_efficiency", new GatherEfficiencyAnalyzer().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_scarcity", new GatherResourceScarcityDetector().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_alternative", new GatherAlternativeResourceFinder().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_seasonal", new GatherSeasonalResource().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_biome_map", new GatherBiomeResourceMap().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_dimension_map", new GatherDimensionResourceMap().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_tree_chopper", new GatherTreeChopper().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_leaf_collector", new GatherLeafCollector().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_sapling_collector", new GatherSaplingCollector().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_flower_picker", new GatherFlowerPicker().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_mushroom_picker", new GatherMushroomPicker().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_berry_harvester", new GatherBerryHarvester().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_kelp_harvester", new GatherKelpHarvester().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_seagrass_collector", new GatherSeagrassCollector().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_coral_collector", new GatherCoralCollector().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_honey_collector", new GatherHoneyCollector().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_snow_collector", new GatherSnowCollector().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_cobweb_collector", new GatherCobwebCollector().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_bamboo_harvester", new GatherBambooHarvester().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_sugar_cane_harvester", new GatherSugarCaneHarvester().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
        this.advancedGatherStatuses.put("gather_cactus_harvester", new GatherCactusHarvester().plan(query, currentTick, dimension, freeCapacity, this.totalItemsCollected, this.containerStoreCount, this.inventoryController.isInventoryPressured(), raining, thundering, danger, toolStock, variety));
    }

    private String resolveMiningSurfaceQuery(CompanionEntity companion) {
        String taskQuery = this.currentTask == null ? "" : normalizeResourceQuery(this.currentTask.resourceQuery());
        String requestedQuery = companion == null ? "" : normalizeResourceQuery(companion.getBehaviorSettings().getRequestedResource());
        String activeQuery = normalizeResourceQuery(this.miningQuery);
        if (isMiningQuery(activeQuery)) {
            return activeQuery;
        }
        if (isMiningQuery(taskQuery)) {
            return taskQuery;
        }
        if (isMiningQuery(requestedQuery)) {
            return requestedQuery;
        }
        return "";
    }

    private BlockPos resolveMiningSurfaceFocus(CompanionEntity companion, String query) {
        if (this.miningTargetPos != null) {
            return this.miningTargetPos.toImmutable();
        }
        if (this.currentTarget != null && isMiningQuery(query)) {
            return this.currentTarget.toImmutable();
        }
        if (companion == null || companion.getWorld() == null || !isMiningQuery(query)) {
            return null;
        }
        return companion.getBlockPos().toImmutable();
    }

    private List<BlockPos> collectMiningVeinCandidates(ServerWorld serverWorld, BlockPos focus, String query) {
        if (serverWorld == null || focus == null) {
            return List.of();
        }
        List<BlockPos> candidates = new ArrayList<>();
        BlockState focusState = serverWorld.getBlockState(focus);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    BlockPos candidatePos = focus.add(dx, dy, dz);
                    BlockState candidateState = serverWorld.getBlockState(candidatePos);
                    if (candidateState.isAir()) {
                        continue;
                    }
                    if (!focusState.isAir() && candidateState.isOf(focusState.getBlock())) {
                        candidates.add(candidatePos.toImmutable());
                        continue;
                    }
                    if (matchesMiningQuery(candidateState, query)) {
                        candidates.add(candidatePos.toImmutable());
                    }
                }
            }
        }
        return List.copyOf(candidates);
    }

    private int estimateMiningCorridorLength(CompanionEntity companion, BlockPos focus, int targetY) {
        if (focus == null) {
            return 0;
        }
        int distanceToFocus = companion == null ? 0 : manhattanDistance(companion.getBlockPos(), focus);
        int targetDepthGap = Math.abs(focus.getY() - targetY);
        return Math.min(96, Math.max(0, distanceToFocus + targetDepthGap));
    }

    private boolean shouldUseDeepMiningSpacing(MiningDepthController.DepthPlan depthPlan, BlockPos focus) {
        if (depthPlan == null) {
            return false;
        }
        if ("diamond".equals(depthPlan.resource()) || "netherite".equals(depthPlan.resource()) || "redstone".equals(depthPlan.resource())) {
            return true;
        }
        return focus != null && focus.getY() <= 0;
    }

    private MiningHazardSnapshot scanMiningHazards(ServerWorld serverWorld, BlockPos focus) {
        if (serverWorld == null || focus == null) {
            return new MiningHazardSnapshot(false, false, false, 0);
        }
        boolean lavaRisk = false;
        boolean gravelRisk = false;
        boolean waterRisk = false;
        int nearbyHazards = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -1; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos samplePos = focus.add(dx, dy, dz);
                    BlockState sampleState = serverWorld.getBlockState(samplePos);
                    if (sampleState.isAir()) {
                        continue;
                    }
                    if (sampleState.isOf(Blocks.LAVA) || sampleState.isOf(Blocks.MAGMA_BLOCK)) {
                        lavaRisk = true;
                        nearbyHazards++;
                        continue;
                    }
                    if (sampleState.isOf(Blocks.WATER)) {
                        waterRisk = true;
                        nearbyHazards++;
                        continue;
                    }
                    if (sampleState.isOf(Blocks.GRAVEL)
                        || sampleState.isOf(Blocks.SAND)
                        || sampleState.isOf(Blocks.RED_SAND)) {
                        if (samplePos.getY() >= focus.getY()) {
                            gravelRisk = true;
                            nearbyHazards++;
                        }
                    }
                }
            }
        }
        return new MiningHazardSnapshot(lavaRisk, gravelRisk, waterRisk, nearbyHazards);
    }

    private boolean hasNearbyCaveOpening(ServerWorld serverWorld, BlockPos focus) {
        if (serverWorld == null || focus == null) {
            return false;
        }
        int exposedAir = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (serverWorld.getBlockState(focus.add(dx, dy, dz)).isAir()) {
                        exposedAir++;
                        if (exposedAir >= 8) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private BlockPos resolveMiningReturnAnchor(CompanionEntity companion) {
        if (this.currentSearchAnchor != null) {
            return this.currentSearchAnchor.toImmutable();
        }
        if (this.lastVerifiedGatherOrigin != null) {
            return this.lastVerifiedGatherOrigin.toImmutable();
        }
        if (companion != null && companion.getOwnerPlayer() != null) {
            return companion.getOwnerPlayer().getBlockPos().toImmutable();
        }
        return companion == null ? null : companion.getBlockPos().toImmutable();
    }

    private boolean hasMiningSupportBlocks() {
        return this.inventoryController.countMatchingTarget("cobblestone")
            + this.inventoryController.countMatchingTarget("stone")
            + this.inventoryController.countMatchingTarget("netherrack") > 0;
    }

    private int countNearbyExperienceOrbs(CompanionEntity companion, ServerWorld serverWorld) {
        if (companion == null || serverWorld == null) {
            return 0;
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        return serverWorld.getEntitiesByClass(
            ExperienceOrbEntity.class,
            companion.getBoundingBox().expand(XP_ORB_RADIUS),
            ExperienceOrbEntity::isAlive
        ).stream()
            .filter(entity -> owner == null || owner.squaredDistanceTo(entity) > PLAYER_XP_PRIORITY_DIST * PLAYER_XP_PRIORITY_DIST)
            .toList()
            .size();
    }

    private int estimateRawOreInventory(String query) {
        String normalized = normalizeResourceQuery(query);
        return switch (normalized) {
            case "iron" -> this.inventoryController.countMatchingTarget("raw_iron");
            case "gold" -> this.inventoryController.countMatchingTarget("raw_gold");
            case "copper" -> this.inventoryController.countMatchingTarget("raw_copper");
            default -> 0;
        };
    }

    private int estimateFuelInventory() {
        return this.inventoryController.countMatchingTarget("coal")
            + this.inventoryController.countMatchingTarget("charcoal")
            + this.inventoryController.countMatchingTarget("lava_bucket");
    }

    private String statusFragmentValue(String status, String key, String fallback) {
        if (status == null || status.isBlank() || key == null || key.isBlank()) {
            return fallback;
        }
        String[] segments = status.split(":");
        for (String segment : segments) {
            int separator = segment.indexOf('=');
            if (separator <= 0) {
                continue;
            }
            String segmentKey = segment.substring(0, separator);
            if (segmentKey.equals(key)) {
                String value = segment.substring(separator + 1);
                return value.isBlank() ? fallback : value;
            }
        }
        return fallback;
    }

    private boolean matchesMiningQuery(BlockState state, String query) {
        if (state == null || state.isAir()) {
            return false;
        }
        String blockId = Registries.BLOCK.getId(state.getBlock()).getPath();
        String normalized = normalizeResourceQuery(query);
        if (normalized.isBlank()) {
            return blockId.contains("ore") || blockId.contains("debris");
        }
        return switch (normalized) {
            case "diamond" -> blockId.contains("diamond_ore");
            case "netherite" -> blockId.contains("ancient_debris");
            case "redstone" -> blockId.contains("redstone_ore");
            case "iron" -> blockId.contains("iron_ore");
            case "gold" -> blockId.contains("gold_ore");
            case "coal" -> blockId.contains("coal_ore");
            case "lapis" -> blockId.contains("lapis_ore");
            case "emerald" -> blockId.contains("emerald_ore");
            case "copper" -> blockId.contains("copper_ore");
            case "quartz" -> blockId.contains("quartz_ore");
            case "stone" -> blockId.contains("stone") || blockId.contains("deepslate");
            case "ore" -> blockId.contains("ore") || blockId.contains("debris");
            default -> blockId.contains(normalized);
        };
    }

    private boolean holdsMiningTool(CompanionEntity companion) {
        if (companion == null) {
            return false;
        }
        ItemStack mainHand = companion.getMainHandStack();
        if (mainHand.isEmpty()) {
            return false;
        }
        String itemId = Registries.ITEM.getId(mainHand.getItem()).getPath();
        return itemId.contains("pickaxe");
    }

    private boolean isMiningQuery(String query) {
        String normalized = normalizeResourceQuery(query);
        if (normalized.isBlank()) {
            return false;
        }
        return normalized.contains("ore")
            || normalized.contains("diamond")
            || normalized.contains("netherite")
            || normalized.contains("ancient_debris")
            || normalized.contains("coal")
            || normalized.contains("iron")
            || normalized.contains("gold")
            || normalized.contains("copper")
            || normalized.contains("lapis")
            || normalized.contains("emerald")
            || normalized.contains("redstone")
            || normalized.contains("quartz")
            || normalized.contains("stone");
    }

    private static int manhattanDistance(BlockPos first, BlockPos second) {
        if (first == null || second == null) {
            return 0;
        }
        return Math.abs(first.getX() - second.getX())
            + Math.abs(first.getY() - second.getY())
            + Math.abs(first.getZ() - second.getZ());
    }

    private record MiningHazardSnapshot(boolean lavaRisk, boolean gravelRisk, boolean waterRisk, int nearbyHazards) {}

    // ── Harvest entry point ────────────────────────────────────────────

    private void harvest(CompanionEntity companion, BlockPos pos, String query) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }

        BlockState state = serverWorld.getBlockState(pos);
        ItemStack expected = resultFor(state);
        if (expected.isEmpty()) {
            return;
        }
        if (isCropState(state)) {
            harvestCrop(companion, serverWorld, pos, query, state);
            return;
        }
        if (state.isIn(BlockTags.LOGS)) {
            chopTree(companion, serverWorld, pos, query);
            return;
        }
        // Start progressive mining instead of instant break
        startProgressiveMining(companion, pos, query);
    }

    private void harvestCrop(CompanionEntity companion, ServerWorld serverWorld, BlockPos pos, String query, BlockState state) {
        if (!isMatureCropState(state)) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:crop-not-ready");
            return;
        }
        if (!hasDirectBlockInteraction(companion, pos)) {
            navigateToCachedOrDirect(companion, pos, 1.0D, "gather_crop");
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:reposition:crop_los");
            return;
        }
        String cropType = cropTypeForState(state);
        int verifiedSameFaceHarvestDepth = estimateVerifiedSameFaceHarvestDepth(companion, pos);
        companion.swingHand(Hand.MAIN_HAND);
        // Collect drops into inventory instead of dropping to ground (CRITICAL 4 consistency)
        List<ItemStack> drops = net.minecraft.block.Block.getDroppedStacks(state, serverWorld, pos, null, companion, companion.getMainHandStack());
        boolean broke = serverWorld.breakBlock(pos, false, companion);
        boolean removed = broke && serverWorld.getBlockState(pos).isAir();
        if (removed) {
            for (ItemStack drop : drops) {
                this.inventoryController.add(drop);
            }
        }
        if (!removed) {
            companion.getMemorySystem().recordActionOutcome(
                "gather_" + query,
                false,
                companion.getWorld().getTime(),
                pos,
                "Failed to verify crop harvest for " + cropType
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:failed-crop");
            return;
        }
        boolean replanted = this.inventoryController.extractPlantableCrop(cropType)
            .map(planting -> {
                if (!serverWorld.getBlockState(pos).isAir()) {
                    this.inventoryController.returnStack(seedStackForCropType(cropType));
                    return false;
                }
                serverWorld.setBlockState(pos, planting.cropState());
                return true;
            })
            .orElse(false);
        rememberVerifiedSameFaceHarvest(companion, verifiedSameFaceHarvestDepth);
        if (this.currentTask != null) {
            rememberLocalFrontier(companion, this.currentTask, pos);
        }
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            "Harvested mature crop for " + cropType + (replanted ? " and replanted it" : " without replanting"),
            3,
            companion.getWorld().getTime(),
            pos
        );
        companion.getBehaviorSettings().setLastWorkCycleSummary(replanted ? "gather:crop-replanted" : "gather:crop-harvest");
        AiCompanionMod.LOGGER.info("Gather result: harvested crop type={} replanted={} at={}", cropType, replanted, formatPos(pos));
    }

    private void chopTree(CompanionEntity companion, ServerWorld serverWorld, BlockPos pos, String query) {
        BlockPos base = findTreeBase(serverWorld, pos);
        if (!hasDirectBlockInteraction(companion, base)) {
            navigateToCachedOrDirect(companion, base, 1.0D, "gather_tree");
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:reposition:tree_los");
            return;
        }
        int brokenLogs = 0;
        for (int offset = 0; offset < MAX_TREE_HEIGHT; offset++) {
            BlockPos target = base.up(offset);
            BlockState targetState = serverWorld.getBlockState(target);
            if (!targetState.isIn(BlockTags.LOGS)) {
                if (offset > 0) {
                    break;
                }
                return;
            }
            if (!hasDirectBlockInteraction(companion, target)) {
                navigateToCachedOrDirect(companion, target, 1.0D, "gather_tree");
                companion.getBehaviorSettings().setLastWorkCycleSummary("gather:reposition:tree_segment_los");
                break;
            }
            companion.swingHand(Hand.MAIN_HAND);
            // Collect drops into inventory instead of dropping to ground (CRITICAL 4 consistency)
            List<ItemStack> logDrops = net.minecraft.block.Block.getDroppedStacks(targetState, serverWorld, target, null, companion, companion.getMainHandStack());
            if (serverWorld.breakBlock(target, false, companion)) {
                brokenLogs++;
                for (ItemStack drop : logDrops) {
                    this.inventoryController.add(drop);
                }
                // Tool durability (CRITICAL 2)
                ItemStack tool = companion.getMainHandStack();
                if (!tool.isEmpty() && tool.isDamageable()) {
                    tool.damage(1, companion, EquipmentSlot.MAINHAND);
                }
            } else if (brokenLogs == 0) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("gather:failed-tree");
                return;
            } else {
                break;
            }
        }
        if (brokenLogs <= 0) {
            return;
        }
        boolean replanted = replantSaplingAtBase(serverWorld, base);
        rememberVerifiedSameFaceHarvest(companion, Math.max(1, brokenLogs));
        if (this.currentTask != null) {
            rememberLocalFrontier(companion, this.currentTask, base);
        }
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            "Chopped tree logs=" + brokenLogs + (replanted ? " and replanted a sapling" : ""),
            3,
            companion.getWorld().getTime(),
            base
        );
        companion.getBehaviorSettings().setLastWorkCycleSummary(replanted ? "gather:tree-replanted" : "gather:tree-chopped");
        AiCompanionMod.LOGGER.info("Gather result: chopped tree logs={} replanted={} at={}", brokenLogs, replanted, formatPos(base));
    }

    private ItemStack resultFor(BlockState state) {
        if (state.isIn(BlockTags.LOGS)) {
            return new ItemStack(Items.OAK_LOG);
        }
        if (state.isOf(Blocks.COAL_ORE) || state.isOf(Blocks.DEEPSLATE_COAL_ORE)) {
            return new ItemStack(Items.COAL);
        }
        if (state.isOf(Blocks.STONE) || state.isOf(Blocks.COBBLESTONE)) {
            return new ItemStack(Items.COBBLESTONE);
        }
        if (state.isOf(Blocks.DIRT) || state.isOf(Blocks.GRASS_BLOCK) || state.isOf(Blocks.COARSE_DIRT)) {
            return new ItemStack(Items.DIRT);
        }
        if (state.isOf(Blocks.SAND)) {
            return new ItemStack(Items.SAND);
        }
        if (state.isOf(Blocks.RED_SAND)) {
            return new ItemStack(Items.RED_SAND);
        }
        if (state.isOf(Blocks.CRAFTING_TABLE)) {
            return new ItemStack(Items.CRAFTING_TABLE);
        }
        if (state.isOf(Blocks.FURNACE)) {
            return new ItemStack(Items.FURNACE);
        }
        if (state.isOf(Blocks.CHEST)) {
            return new ItemStack(Items.CHEST);
        }
        if (state.isOf(Blocks.BARREL)) {
            return new ItemStack(Items.BARREL);
        }
        if (state.isOf(Blocks.WHEAT)) {
            return new ItemStack(Items.WHEAT);
        }
        if (state.isOf(Blocks.CARROTS)) {
            return new ItemStack(Items.CARROT);
        }
        if (state.isOf(Blocks.POTATOES)) {
            return new ItemStack(Items.POTATO);
        }
        if (state.isOf(Blocks.BEETROOTS)) {
            return new ItemStack(Items.BEETROOT);
        }
        return ItemStack.EMPTY;
    }

    private boolean isCropState(BlockState state) {
        return state != null && state.getBlock() instanceof CropBlock;
    }

    private boolean isMatureCropState(BlockState state) {
        return state != null
            && state.getBlock() instanceof CropBlock cropBlock
            && cropBlock.isMature(state);
    }

    private String cropTypeForState(BlockState state) {
        if (state == null) {
            return "";
        }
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
        return "";
    }

    private ItemStack seedStackForCropType(String cropType) {
        return switch (cropType) {
            case "wheat" -> new ItemStack(Items.WHEAT_SEEDS);
            case "carrot" -> new ItemStack(Items.CARROT);
            case "potato" -> new ItemStack(Items.POTATO);
            case "beetroot" -> new ItemStack(Items.BEETROOT_SEEDS);
            default -> ItemStack.EMPTY;
        };
    }

    private BlockPos findTreeBase(ServerWorld world, BlockPos pos) {
        BlockPos base = pos.toImmutable();
        while (base.getY() > world.getBottomY()) {
            BlockPos below = base.down();
            if (!world.getBlockState(below).isIn(BlockTags.LOGS)) {
                break;
            }
            base = below.toImmutable();
        }
        return base;
    }

    private boolean replantSaplingAtBase(ServerWorld serverWorld, BlockPos base) {
        if (serverWorld == null || base == null || !serverWorld.getBlockState(base).isAir()) {
            return false;
        }
        List<ItemStack> saplings = this.inventoryController.extractMatchingStacks("sapling", 1);
        if (saplings.isEmpty()) {
            return false;
        }
        BlockState saplingState = saplingStateForItem(saplings.getFirst().getItem());
        if (saplingState.isAir()) {
            saplings.forEach(this.inventoryController::returnStack);
            return false;
        }
        serverWorld.setBlockState(base, saplingState);
        return true;
    }

    private BlockState saplingStateForItem(Item item) {
        if (item == Items.SPRUCE_SAPLING) {
            return Blocks.SPRUCE_SAPLING.getDefaultState();
        }
        if (item == Items.BIRCH_SAPLING) {
            return Blocks.BIRCH_SAPLING.getDefaultState();
        }
        if (item == Items.JUNGLE_SAPLING) {
            return Blocks.JUNGLE_SAPLING.getDefaultState();
        }
        if (item == Items.ACACIA_SAPLING) {
            return Blocks.ACACIA_SAPLING.getDefaultState();
        }
        if (item == Items.DARK_OAK_SAPLING) {
            return Blocks.DARK_OAK_SAPLING.getDefaultState();
        }
        if (item == Items.CHERRY_SAPLING) {
            return Blocks.CHERRY_SAPLING.getDefaultState();
        }
        if (item == Items.OAK_SAPLING) {
            return Blocks.OAK_SAPLING.getDefaultState();
        }
        return Blocks.AIR.getDefaultState();
    }

    private void storeNearby(CompanionEntity companion) {
        String storageCategory = preferredChestCategoryForCarriedItems();
        BlockPos containerPos = findNearestChest(companion, companion.getBlockPos(), CHEST_SEARCH_RADIUS);
        if (containerPos == null) {
            rememberStorageDecision(StorageDecision.STORE_IN_NEARBY_CONTAINER, storageCategory, null, companion.getWorld().getTime(), "no_container_available");
            companion.getMemorySystem().recordActionOutcome(
                "gather_store_container",
                false,
                companion.getWorld().getTime(),
                companion.getBlockPos(),
                "No reliable nearby container was available for storage"
            );
            return;
        }
        rememberStorageDecision(StorageDecision.STORE_IN_NEARBY_CONTAINER, storageCategory, containerPos, companion.getWorld().getTime(), "selected_storage_container");
        storeInChest(companion, containerPos, "", 0);
    }

    private boolean tryPickupNearbyDrops(CompanionEntity companion, String requestedQuery, int requestedAmount) {
        if (companion.getPerceptionSnapshot().nearbyDroppedItemCount() == 0
            || companion.getPerceptionSnapshot().nearbyHostileCount() > 0
            || companion.getPerceptionSnapshot().isCompanionLowHealth()
            || companion.getWorld().getTime() - this.lastPickupTick < PICKUP_COOLDOWN_TICKS) {
            return false;
        }

        ServerPlayerEntity owner = companion.getOwnerPlayer();
        ItemEntity target = companion.getWorld()
            .getEntitiesByClass(ItemEntity.class, companion.getBoundingBox().expand(ITEM_DETECT_RADIUS), item -> item.isAlive() && !item.getStack().isEmpty())
            .stream()
            .filter(item -> owner == null || owner.getBlockPos().isWithinDistance(item.getBlockPos(), MAX_PICKUP_DIST_FROM_PLAYER))
            .filter(item -> shouldGather(companion, item.getStack(), requestedQuery))
            .max(java.util.Comparator.comparingDouble(item -> droppedItemScore(companion, item, requestedQuery)))
            .orElse(null);
        if (target == null || droppedItemScore(companion, target, requestedQuery) < 2.0D) {
            return false;
        }

        if (companion.squaredDistanceTo(target) > 4.0D) {
            companion.getNavigation().startMovingTo(target, 1.05D);
            return true;
        }

        int before = requestedQuery.isBlank() ? 0 : this.inventoryController.countMatchingTarget(requestedQuery);
        int beforeCarry = this.inventoryController.totalItemCount();
        ItemStack recovered = target.getStack().copy();
        companion.swingHand(Hand.MAIN_HAND);
        this.lastPickupTick = companion.getWorld().getTime();
        this.inventoryController.add(recovered);
        recordGatheredStack(recovered);
        int after = requestedQuery.isBlank() ? before : this.inventoryController.countMatchingTarget(requestedQuery);
        int afterCarry = this.inventoryController.totalItemCount();
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            "Recovered nearby dropped item: " + recovered.getName().getString(),
            2,
            companion.getWorld().getTime(),
            target.getBlockPos()
        );
        companion.getMemorySystem().recordActionOutcome(
            "pickup_drops",
            true,
            companion.getWorld().getTime(),
            target.getBlockPos(),
            "Recovered nearby dropped item " + recovered.getName().getString()
        );
        if (!requestedQuery.isBlank() && after > before) {
            rememberVerifiedSameFaceMaterialGain(companion, after - before);
            triggerQueuedPostGatherStorageRefreshOnVerifiedCarryGain(companion, companion.getOwnerPlayer(), before, after, beforeCarry, afterCarry);
            companion.getMemorySystem().recordActionOutcome(
                "gather_" + requestedQuery,
                true,
                companion.getWorld().getTime(),
                target.getBlockPos(),
                "Verified gathered " + requestedQuery + " progress " + after + "/" + requestedAmount
            );
            companion.getMemorySystem().registerLearnedSkill(
                currentGatherSkillName(requestedQuery),
                "gather",
                currentGatherSkillDescriptionCode(requestedQuery),
                "gather",
                companion.getWorld().getTime(),
                new java.util.LinkedHashSet<>(List.of(requestedQuery, primaryCarriedCategory()))
            );
            companion.getMemorySystem().recordSkillExecution(
                currentGatherSkillName(requestedQuery),
                "gather",
                true,
                companion.getWorld().getTime(),
                "gather:pickup_progress",
                target.getBlockPos()
            );
            refreshV6LearningStatus(companion, requestedQuery);
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary("gather:pickup-drop");
        target.discard();
        reportOwner(companion, "gather.picked_up", "주웠어: {item}", Map.of("item", recovered.getName().getString()));
        AiCompanionMod.LOGGER.info("Gather result: recovered dropped item={} query={}", recovered.getName().getString(), requestedQuery);
        return true;
    }

    private void collectNearbyExperienceOrbs(CompanionEntity companion) {
        if (companion == null || !(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        ExperienceOrbEntity orb = serverWorld.getEntitiesByClass(
            ExperienceOrbEntity.class,
            companion.getBoundingBox().expand(XP_ORB_RADIUS),
            ExperienceOrbEntity::isAlive
        ).stream()
            .filter(entity -> owner == null || owner.squaredDistanceTo(entity) > PLAYER_XP_PRIORITY_DIST * PLAYER_XP_PRIORITY_DIST)
            .min(Comparator.comparingDouble(companion::squaredDistanceTo))
            .orElse(null);
        if (orb == null) {
            return;
        }
        if (companion.squaredDistanceTo(orb) > 4.0D) {
            companion.getNavigation().startMovingTo(orb, 1.0D);
            return;
        }
        companion.swingHand(Hand.MAIN_HAND);
        orb.discard();
    }

    private boolean maybeOrganizeInventory(CompanionEntity companion) {
        if (companion == null || this.inventoryController.isEmpty()) {
            return false;
        }
        long gameTime = companion.getWorld().getTime();
        if (!shouldOrganizeInventory(gameTime)) {
            return false;
        }
        return organizeInventory(companion);
    }

    public boolean organizeInventory(CompanionEntity companion) {
        if (companion == null || this.inventoryController.isEmpty()) {
            return false;
        }
        boolean sorted = this.inventoryController.sortStoredItems();
        this.lastOrganizeTick = companion.getWorld().getTime();
        this.organizePauseTicks = ORGANIZE_PAUSE_TICKS;
        companion.getNavigation().stop();
        companion.getBehaviorSettings().setLastWorkCycleSummary("gather:organizing");
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            "Organized carried gather inventory for " + primaryCarriedCategory(),
            2,
            companion.getWorld().getTime(),
            companion.getBlockPos()
        );
        companion.getMemorySystem().recordActionOutcome(
            "gather_organize_inventory",
            sorted,
            companion.getWorld().getTime(),
            companion.getBlockPos(),
            sorted ? "Organized carried gather inventory" : "Inventory was already compact"
        );
        companion.getMemorySystem().registerLearnedSkill(
            "gather_inventory_organize",
            "gather",
            "gather:skill:inventory_organize",
            "organize",
            companion.getWorld().getTime(),
            new java.util.LinkedHashSet<>(List.of(primaryCarriedCategory()))
        );
        companion.getMemorySystem().recordSkillExecution(
            "gather_inventory_organize",
            "gather",
            sorted,
            companion.getWorld().getTime(),
            sorted ? "gather:organize" : "gather:organize:stable",
            companion.getBlockPos()
        );
        companion.getMemorySystem().recordSkillValidation(
            "gather_inventory_organize",
            true,
            "gather:validation:organize",
            companion.getWorld().getTime(),
            companion.getBlockPos()
        );
        refreshV6LearningStatus(companion, "inventory");
        return true;
    }

    private boolean shouldOrganizeInventory(long gameTime) {
        if (gameTime - this.lastOrganizeTick < ORGANIZE_INTERVAL) {
            return false;
        }
        return this.inventoryController.isInventoryPressured()
            || this.inventoryController.estimatedFreeCapacity() <= 8
            || this.inventoryController.storedItemTypeCount() >= 6;
    }

    private String primaryCarriedCategory() {
        Map<String, Integer> counts = this.inventoryController.snapshotStoredItemCounts();
        int combat = 0;
        int food = 0;
        int build = 0;
        int misc = 0;
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            String category = classifyChestCategory(entry.getKey());
            if ("combat".equals(category)) {
                combat += entry.getValue();
            } else if ("food".equals(category)) {
                food += entry.getValue();
            } else if ("build".equals(category)) {
                build += entry.getValue();
            } else {
                misc += entry.getValue();
            }
        }
        int best = Math.max(Math.max(combat, food), Math.max(build, misc));
        if (best <= 0) {
            return "empty";
        }
        if (best == combat) {
            return "combat";
        }
        if (best == food) {
            return "food";
        }
        if (best == build) {
            return "build";
        }
        return "misc";
    }

    public boolean giveToPlayer(CompanionEntity companion, ServerPlayerEntity owner, String requestedTarget, int requestedAmount) {
        if (companion == null || owner == null || this.inventoryController.isEmpty()) {
            resetGiveRetryState();
            return false;
        }
        long gameTime = companion.getWorld().getTime();
        if (gameTime < this.nextGiveRetryTick) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:store-owner-retry");
            return false;
        }
        if (companion.squaredDistanceTo(owner) > GIVE_DISTANCE * GIVE_DISTANCE) {
            navigateToCachedOrDirect(companion, owner.getBlockPos(), 1.05D, "owner_handoff");
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:approach-owner");
            return false;
        }
        if (!companion.canSee(owner)) {
            navigateToCachedOrDirect(companion, owner.getBlockPos(), 1.05D, "owner_handoff");
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:reposition:owner_line_of_sight");
            return false;
        }

        List<ItemStack> extracted = this.inventoryController.extractMatchingStacks(requestedTarget, requestedAmount);
        if (extracted.isEmpty()) {
            resetGiveRetryState();
            return false;
        }
        if (!canOwnerAcceptAny(owner, extracted)) {
            extracted.forEach(this.inventoryController::returnStack);
            this.giveRetryCount++;
            if (this.giveRetryCount <= GIVE_MAX_RETRIES) {
                this.nextGiveRetryTick = gameTime + GIVE_RETRY_TICKS;
                companion.getBehaviorSettings().setLastWorkCycleSummary("gather:store-owner-retry");
                companion.getMemorySystem().recordActionOutcome(
                    "gather_store_owner",
                    false,
                    gameTime,
                    owner.getBlockPos(),
                    "Owner inventory was full for gathered handoff retry " + this.giveRetryCount
                );
                return false;
            }
            dropStacksNearPlayer(companion, owner, extracted);
            resetGiveRetryState();
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:store-owner-drop");
            companion.getMemorySystem().recordActionOutcome(
                "gather_store_owner",
                true,
                gameTime,
                owner.getBlockPos(),
                "Dropped gathered items near owner after repeated full-inventory handoff failures"
            );
            return true;
        }

        int deliveredCount = 0;
        for (ItemStack stack : extracted) {
            ItemStack transfer = stack.copy();
            owner.getInventory().insertStack(transfer);
            int insertedCount = stack.getCount() - transfer.getCount();
            deliveredCount += insertedCount;
            if (!transfer.isEmpty()) {
                this.inventoryController.returnStack(transfer);
            }
        }
        owner.getInventory().markDirty();
        if (deliveredCount <= 0) {
            extracted.forEach(this.inventoryController::returnStack);
            return false;
        }
        companion.swingHand(Hand.MAIN_HAND);
        resetGiveRetryState();
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            "Delivered gathered resources to the owner",
            3,
            gameTime,
            owner.getBlockPos()
        );
        companion.getMemorySystem().recordActionOutcome(
            "gather_store_owner",
            true,
            gameTime,
            owner.getBlockPos(),
            "Delivered gathered resources to the owner"
        );
        rememberStorageDecision(StorageDecision.DELIVER_TO_OWNER, preferredChestCategoryForCarriedItems(), owner.getBlockPos(), gameTime, "owner_handoff_completed");
        companion.getBehaviorSettings().setLastWorkCycleSummary("gather:store-owner");
        AiCompanionMod.LOGGER.info("Gather result: delivered resources to owner={}", owner.getName().getString());
        return true;
    }

    private StorageDecision resolveBackgroundStorageDecision(CompanionEntity companion, ServerPlayerEntity owner) {
        StorageDecision baseDecision = this.inventoryController.chooseStorageDecision(companion, owner);
        if (companion == null || this.inventoryController.isEmpty()) {
            return baseDecision;
        }
        String storageCategory = preferredChestCategoryForCarriedItems();
        double categoryShare = this.inventoryController.categoryShare(storageCategory);
        BlockPos preferredStorageChest = findRememberedChestForCategory(companion, storageCategory);
        boolean hasCategoryChest = preferredStorageChest != null;
        boolean ownerNear = owner != null && companion.squaredDistanceTo(owner) <= 16.0D;
        long age = companion.getWorld().getTime() - this.lastStorageTick;
        boolean recentContainerPreference = this.lastStorageDecision == StorageDecision.STORE_IN_NEARBY_CONTAINER
            && storageCategory.equals(this.lastStorageCategory)
            && age >= 0L
            && age <= 200L;
        if (hasCategoryChest
            && (categoryShare >= 0.55D || this.inventoryController.isInventoryPressured() || recentContainerPreference)
            && (baseDecision == StorageDecision.KEEP || (baseDecision == StorageDecision.DELIVER_TO_OWNER && !ownerNear))) {
            rememberStorageDecision(
                StorageDecision.STORE_IN_NEARBY_CONTAINER,
                storageCategory,
                preferredStorageChest,
                companion.getWorld().getTime(),
                recentContainerPreference ? "recent_container_preference" : "category_chest_available"
            );
            return StorageDecision.STORE_IN_NEARBY_CONTAINER;
        }
        if (ownerNear && this.inventoryController.rareMaterialCount() >= 4) {
            rememberStorageDecision(
                StorageDecision.DELIVER_TO_OWNER,
                storageCategory,
                owner.getBlockPos(),
                companion.getWorld().getTime(),
                "rare_material_owner_handoff"
            );
            return StorageDecision.DELIVER_TO_OWNER;
        }
        rememberStorageDecision(baseDecision, storageCategory, null, companion.getWorld().getTime(), "inventory_policy");
        return baseDecision;
    }

    private StorageDecision resolvePostGatherStorageDecision(CompanionEntity companion, ServerPlayerEntity owner, boolean inventoryEmpty) {
        if (companion == null) {
            return inventoryEmpty ? this.lastStorageDecision : StorageDecision.KEEP;
        }
        if (!inventoryEmpty) {
            return resolveBackgroundStorageDecision(companion, owner);
        }
        StorageDecision expectedDecision = this.inventoryController.chooseExpectedPostGatherStorageDecision(companion, owner);
        long age = companion == null ? Long.MAX_VALUE : companion.getWorld().getTime() - this.lastStorageTick;
        boolean recentManagedStorage = this.lastStorageDecision != StorageDecision.KEEP && age >= 0L && age <= 200L;
        if (expectedDecision == StorageDecision.KEEP && recentManagedStorage) {
            return this.lastStorageDecision;
        }
        if (expectedDecision == StorageDecision.STORE_IN_NEARBY_CONTAINER && !this.lastStorageReason.isBlank()) {
            rememberStorageDecision(
                expectedDecision,
                this.lastStorageCategory.isBlank() ? preferredChestCategoryForCarriedItems() : this.lastStorageCategory,
                this.lastStoragePos,
                companion == null ? this.lastStorageTick : companion.getWorld().getTime(),
                this.lastStorageReason
            );
        }
        return expectedDecision;
    }

    private void rememberStorageDecision(StorageDecision decision, String category, BlockPos pos, long gameTime) {
        rememberStorageDecision(decision, category, pos, gameTime, "");
    }

    private void rememberStorageDecision(StorageDecision decision, String category, BlockPos pos, long gameTime, String reason) {
        this.lastStorageDecision = decision == null ? StorageDecision.KEEP : decision;
        this.lastStorageCategory = category == null ? "" : category;
        this.lastStorageReason = reason == null ? "" : reason;
        this.lastStoragePos = pos == null ? null : pos.toImmutable();
        this.lastStorageTick = gameTime;
    }

    public void pauseGather(CompanionEntity companion, String reason) {
        this.gatherPaused = true;
        this.gatherPauseReason = reason == null ? "" : reason;
        if (companion != null) {
            companion.getNavigation().stop();
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:paused:" + this.gatherPauseReason);
        }
    }

    public void resumeGather(CompanionEntity companion) {
        this.gatherPaused = false;
        this.gatherPauseReason = "";
        if (companion != null) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:resumed");
        }
    }

    public void interruptForPlayerCommand(CompanionEntity companion, String reason) {
        cancelProgressiveMining(companion);
        this.currentTarget = null;
        this.currentTargetFromLocalFrontier = false;
        clearSearchState();
        this.currentTask = null;
        this.gatherPaused = true;
        this.gatherPauseReason = sanitizeReason(reason);
        if (companion != null) {
            companion.getNavigation().stop();
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:interrupted:" + this.gatherPauseReason);
        }
    }

    private boolean shouldPauseGather(CompanionEntity companion, ServerPlayerEntity owner) {
        return companion.getPerceptionSnapshot().nearbyHostileCount() > 0
            || (companion.getPerceptionSnapshot().isCompanionLowHealth() && !this.inventoryController.hasFoodItems())
            || (owner != null && companion.squaredDistanceTo(owner) > MAX_GATHER_RANGE * MAX_GATHER_RANGE);
    }

    private boolean canResumeGather(CompanionEntity companion, ServerPlayerEntity owner) {
        return companion.getPerceptionSnapshot().nearbyHostileCount() == 0
            && !companion.getPerceptionSnapshot().isCompanionLowHealth()
            && (owner == null || companion.squaredDistanceTo(owner) <= MAX_GATHER_RANGE * MAX_GATHER_RANGE);
    }

    private void maintainPausedGather(CompanionEntity companion, ServerPlayerEntity owner) {
        if (companion == null) {
            return;
        }
        if (owner != null && companion.squaredDistanceTo(owner) > GIVE_DISTANCE * GIVE_DISTANCE) {
            navigateToCachedOrDirect(companion, owner.getBlockPos(), 1.05D, "gather_pause");
        } else {
            companion.getNavigation().stop();
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary("gather:paused:" + this.gatherPauseReason);
    }

    private String pauseReason(CompanionEntity companion, ServerPlayerEntity owner) {
        if (owner != null && companion.squaredDistanceTo(owner) > MAX_GATHER_RANGE * MAX_GATHER_RANGE) {
            return "owner_range";
        }
        if (companion.getPerceptionSnapshot().nearbyHostileCount() > 0) {
            return "hostiles";
        }
        if (companion.getPerceptionSnapshot().isCompanionLowHealth()) {
            return "low_health";
        }
        return "safety";
    }

    private boolean canOwnerAcceptAny(ServerPlayerEntity owner, List<ItemStack> stacks) {
        if (owner == null || stacks == null || stacks.isEmpty()) {
            return false;
        }
        if (owner.getInventory().getEmptySlot() >= 0) {
            return true;
        }
        for (ItemStack wanted : stacks) {
            for (int slot = 0; slot < owner.getInventory().size(); slot++) {
                ItemStack current = owner.getInventory().getStack(slot);
                if (current.isEmpty()) {
                    return true;
                }
                if (ItemStack.areItemsAndComponentsEqual(current, wanted) && current.getCount() < current.getMaxCount()) {
                    return true;
                }
            }
        }
        return false;
    }

    private void dropStacksNearPlayer(CompanionEntity companion, ServerPlayerEntity owner, List<ItemStack> stacks) {
        if (companion == null || owner == null || stacks == null || stacks.isEmpty()) {
            return;
        }
        companion.swingHand(Hand.MAIN_HAND);
        for (ItemStack stack : stacks) {
            ItemEntity itemEntity = new ItemEntity(
                companion.getWorld(),
                owner.getX(),
                owner.getY() + 0.75D,
                owner.getZ(),
                stack
            );
            itemEntity.setPickupDelay(10);
            companion.getWorld().spawnEntity(itemEntity);
        }
    }

    private void resetGiveRetryState() {
        this.nextGiveRetryTick = 0L;
        this.giveRetryCount = 0;
    }

    private boolean consumeFoodIfNeeded(CompanionEntity companion) {
        if (companion == null) {
            return false;
        }
        if (companion.getPerceptionSnapshot().nearbyHostileCount() > 0) {
            return false;
        }
        double healthRatio = companion.getMaxHealth() <= 0.0D ? 1.0D : companion.getHealth() / companion.getMaxHealth();
        boolean shouldEat = healthRatio <= GATHER_EAT_HP || companion.getPerceptionSnapshot().isCompanionHungry();
        if (!shouldEat) {
            return false;
        }
        Optional<ItemStack> food = this.inventoryController.extractPreferredFood();
        if (food.isEmpty()) {
            return false;
        }
        ItemStack consumed = food.get();
        companion.setCurrentHand(Hand.MAIN_HAND);
        companion.swingHand(Hand.MAIN_HAND);
        float healAmount = foodHealAmount(consumed);
        companion.heal(healAmount);
        companion.addFood(Math.max(1, (int) healAmount), healAmount * 0.4D);
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            "Ate carried food during gather: " + consumed.getName().getString(),
            2,
            companion.getWorld().getTime(),
            companion.getBlockPos()
        );
        companion.getMemorySystem().recordActionOutcome(
            "gather_eat_food",
            true,
            companion.getWorld().getTime(),
            companion.getBlockPos(),
            "Consumed " + consumed.getName().getString() + " to sustain gathering"
        );
        companion.getBehaviorSettings().setLastWorkCycleSummary("gather:eat");
        return true;
    }

    private boolean maybeSupportOwner(CompanionEntity companion, ServerPlayerEntity owner) {
        if (companion == null || owner == null) {
            return false;
        }
        long gameTime = companion.getWorld().getTime();
        if (gameTime - this.lastOwnerSupportTick < OWNER_SUPPORT_COOLDOWN_TICKS) {
            return false;
        }
        Optional<String> supportTarget = determineOwnerSupportTarget(companion);
        if (supportTarget.isEmpty()) {
            return false;
        }
        String target = supportTarget.get();
        boolean hasCarried = this.inventoryController.countMatchingTarget(target) > 0;
        if (!hasCarried) {
            BlockPos rememberedChest = findRememberedChestForItem(companion, target);
            if (rememberedChest != null && retrieveFromChest(companion, rememberedChest, target, 1)) {
                this.lastOwnerSupportTick = gameTime;
                this.lastOwnerSupportTarget = target;
                companion.getBehaviorSettings().setLastWorkCycleSummary("gather:retrieve-support:" + target);
                return true;
            }
        }
        if (this.inventoryController.countMatchingTarget(target) <= 0) {
            return false;
        }
        if (companion.squaredDistanceTo(owner) > OWNER_SUPPORT_RANGE * OWNER_SUPPORT_RANGE) {
            navigateToCachedOrDirect(companion, owner.getBlockPos(), 1.05D, "owner_support");
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:support-approach:" + target);
            return true;
        }
        boolean delivered = giveToPlayer(companion, owner, target, 1);
        if (delivered) {
            this.lastOwnerSupportTick = gameTime;
            this.lastOwnerSupportTarget = target;
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:support-owner:" + target);
        }
        return delivered;
    }

    private Optional<String> determineOwnerSupportTarget(CompanionEntity companion) {
        if (companion == null || companion.getPerceptionSnapshot().playerState().isEmpty()) {
            return Optional.empty();
        }
        var playerState = companion.getPerceptionSnapshot().playerState().get();
        if (playerState.foodLevel() <= OWNER_LOW_FOOD_LEVEL) {
            return preferredOwnerSupportFoodTarget(companion);
        }
        if (playerState.health() <= OWNER_LOW_HEALTH) {
            Optional<String> foodSupport = preferredOwnerSupportFoodTarget(companion);
            if (foodSupport.isPresent()) {
                return foodSupport;
            }
        }
        if (companion.getPerceptionSnapshot().nearbyHostileCount() > 0) {
            if (this.inventoryController.countMatchingTarget("arrow") > 0 || findRememberedChestForItem(companion, "arrow") != null) {
                return Optional.of("arrow");
            }
        }
        return Optional.empty();
    }

    private Optional<String> preferredOwnerSupportFoodTarget(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        Optional<String> carriedFood = this.inventoryController.preferredFoodTargetId();
        if (carriedFood.isPresent()) {
            return carriedFood;
        }
        return preferredRememberedFoodTarget(companion);
    }

    private float foodHealAmount(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0.0F;
        }
        if (stack.isOf(Items.GOLDEN_CARROT)) {
            return 6.0F;
        }
        if (stack.isOf(Items.COOKED_BEEF) || stack.isOf(Items.COOKED_PORKCHOP)) {
            return 5.0F;
        }
        if (stack.isOf(Items.COOKED_CHICKEN) || stack.isOf(Items.BREAD)) {
            return 4.0F;
        }
        return 2.0F;
    }

    private void triggerQueuedPostGatherStorageRefreshOnVerifiedCarryGain(
        CompanionEntity companion,
        ServerPlayerEntity owner,
        int beforeRequested,
        int afterRequested,
        int beforeCarry,
        int afterCarry
    ) {
        if (!shouldRefreshQueuedStorageOnVerifiedGatherCarryGain(beforeRequested, afterRequested, beforeCarry, afterCarry) || owner == null) {
            return;
        }
        this.lastVerifiedRequestedCarryCount = afterRequested;
        this.lastVerifiedGatherCarryCount = afterCarry;
        refreshQueuedPostGatherStorage(companion, owner);
    }

    private boolean syncVerifiedGatherCarryState(String query) {
        int currentRequested = this.inventoryController.countMatchingTarget(query);
        int currentCarry = this.inventoryController.totalItemCount();
        boolean grew = shouldRefreshQueuedStorageOnVerifiedGatherCarryGain(
            this.lastVerifiedRequestedCarryCount,
            currentRequested,
            this.lastVerifiedGatherCarryCount,
            currentCarry
        );
        this.lastVerifiedRequestedCarryCount = currentRequested;
        this.lastVerifiedGatherCarryCount = currentCarry;
        return grew;
    }

    static boolean shouldRefreshQueuedStorageOnVerifiedGatherCarryGain(int beforeRequested, int afterRequested, int beforeCarry, int afterCarry) {
        return afterRequested > beforeRequested || afterCarry > beforeCarry;
    }

    private double droppedItemScore(CompanionEntity companion, ItemEntity item, String requestedQuery) {
        double score = 1.0D + Math.max(0.0D, 8.0D - companion.distanceTo(item));
        ItemStack stack = item.getStack();
        if (!requestedQuery.isBlank() && matchesRequestedDrop(requestedQuery, stack)) {
            score += 10.0D;
        }
        if (isValuableDrop(stack)) {
            score += 8.0D;
        }
        boolean recentCombat = companion.getMemorySystem().snapshot().stream()
            .limit(6)
            .anyMatch(event -> event.summary().contains("combat") || event.summary().contains("hostile"));
        if (recentCombat && isValuableDrop(stack)) {
            score += 4.0D;
        }
        return score;
    }

    private boolean matchesRequestedDrop(String requestedQuery, ItemStack stack) {
        return switch (requestedQuery) {
            case "wood" -> stack.isOf(Items.OAK_LOG) || stack.isOf(Items.SPRUCE_LOG) || stack.isOf(Items.BIRCH_LOG) || stack.isOf(Items.JUNGLE_LOG) || stack.isOf(Items.ACACIA_LOG) || stack.isOf(Items.DARK_OAK_LOG) || stack.isOf(Items.MANGROVE_LOG) || stack.isOf(Items.CHERRY_LOG) || stack.isOf(Items.PALE_OAK_LOG);
            case "coal" -> stack.isOf(Items.COAL);
            case "stone" -> stack.isOf(Items.COBBLESTONE) || stack.isOf(Items.STONE);
            case "dirt" -> stack.isOf(Items.DIRT);
            case "sand" -> stack.isOf(Items.SAND) || stack.isOf(Items.RED_SAND);
            case "utility" -> stack.isOf(Items.CRAFTING_TABLE) || stack.isOf(Items.FURNACE) || stack.isOf(Items.CHEST) || stack.isOf(Items.BARREL);
            case "food" -> stack.isOf(Items.WHEAT) || stack.isOf(Items.CARROT) || stack.isOf(Items.POTATO) || stack.isOf(Items.BEETROOT);
            default -> false;
        };
    }

    private boolean isValuableDrop(ItemStack stack) {
        Item item = stack.getItem();
        return item == Items.IRON_INGOT
            || item == Items.GOLD_INGOT
            || item == Items.DIAMOND
            || item == Items.EMERALD
            || item == Items.BOW
            || item == Items.CROSSBOW
            || item == Items.SHIELD
            || item == Items.IRON_SWORD
            || item == Items.IRON_PICKAXE
            || item == Items.ARROW
            || item == Items.STRING
            || item == Items.ROTTEN_FLESH
            || item == Items.BONE
            || item == Items.GUNPOWDER;
    }

    public boolean storeInChest(CompanionEntity companion, BlockPos chestPos, String requestedTarget, int requestedAmount) {
        if (companion == null || chestPos == null) {
            return false;
        }
        if (companion.squaredDistanceTo(chestPos.getX() + 0.5D, chestPos.getY(), chestPos.getZ() + 0.5D) > CHEST_INTERACT_RANGE * CHEST_INTERACT_RANGE) {
            navigateToCachedOrDirect(companion, chestPos, 1.0D, "container_route");
            return false;
        }
        if (!hasDirectBlockInteraction(companion, chestPos)) {
            navigateToCachedOrDirect(companion, chestPos, 1.0D, "container_route");
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:reposition:container_line_of_sight");
            return false;
        }
        BlockEntity blockEntity = companion.getWorld().getBlockEntity(chestPos);
        if (!(blockEntity instanceof Inventory inventory)) {
            rememberFailedContainer(companion, chestPos, "stale container");
            return false;
        }
        String intendedCategory = resolveChestCategoryHint(requestedTarget);
        companion.swingHand(Hand.MAIN_HAND);
        boolean moved = this.inventoryController.storeMatchingInInventory(inventory, requestedTarget, requestedAmount);
        rememberChestContent(companion, chestPos, inventory, intendedCategory);
        if (moved) {
            this.containerStoreCount++;
            reportOwner(companion, "storage.stored", "상자에 넣었어.");
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Stored gathered resources in a nearby container",
                3,
                companion.getWorld().getTime(),
                chestPos
            );
            companion.getMemorySystem().recordActionOutcome(
                "gather_store_container",
                true,
                companion.getWorld().getTime(),
                chestPos,
                "Stored gathered resources in a nearby container"
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:store-container:" + intendedCategory);
        } else {
            rememberFailedContainer(companion, chestPos, "container full or blocked");
            companion.getMemorySystem().recordActionOutcome(
                "gather_store_container",
                false,
                companion.getWorld().getTime(),
                chestPos,
                "Nearby container could not accept carried resources"
            );
        }
        return moved;
    }

    public boolean retrieveFromChest(CompanionEntity companion, BlockPos chestPos, String requestedTarget, int requestedAmount) {
        if (companion == null || chestPos == null || requestedTarget == null || requestedTarget.isBlank()) {
            return false;
        }
        if (companion.squaredDistanceTo(chestPos.getX() + 0.5D, chestPos.getY(), chestPos.getZ() + 0.5D) > CHEST_INTERACT_RANGE * CHEST_INTERACT_RANGE) {
            navigateToCachedOrDirect(companion, chestPos, 1.0D, "container_route");
            return false;
        }
        if (!hasDirectBlockInteraction(companion, chestPos)) {
            navigateToCachedOrDirect(companion, chestPos, 1.0D, "container_route");
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:reposition:container_line_of_sight");
            return false;
        }
        BlockEntity blockEntity = companion.getWorld().getBlockEntity(chestPos);
        if (!(blockEntity instanceof Inventory inventory)) {
            rememberFailedContainer(companion, chestPos, "stale container");
            return false;
        }
        companion.swingHand(Hand.MAIN_HAND);
        boolean moved = this.inventoryController.retrieveMatchingFromInventory(inventory, requestedTarget, requestedAmount);
        rememberChestContent(companion, chestPos, inventory, rememberedChestCategory(companion, chestPos));
        if (moved) {
            this.containerRetrieveCount++;
            reportOwner(companion, "storage.retrieved", "상자에서 꺼냈어.");
            companion.getMemorySystem().recordActionOutcome(
                "gather_retrieve_container",
                true,
                companion.getWorld().getTime(),
                chestPos,
                "Retrieved " + requestedTarget + " from nearby container"
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:retrieve-container");
        } else {
            companion.getMemorySystem().recordActionOutcome(
                "gather_retrieve_container",
                false,
                companion.getWorld().getTime(),
                chestPos,
                "No matching items were retrieved from nearby container"
            );
        }
        return moved;
    }

    private BlockPos findRememberedChestForItem(CompanionEntity companion, String requestedTarget) {
        if (companion == null || requestedTarget == null || requestedTarget.isBlank()) {
            return null;
        }
        String requestedCategory = resolveChestCategoryHint(requestedTarget);
        BlockPos bestRemembered = this.chestMemories.values().stream()
            .filter(memory -> memory.items().stream().anyMatch(item -> rememberedItemMatches(item.itemId(), requestedTarget) && item.count() > 0))
            .filter(memory -> !isKnownFailedContainer(companion, memory.position()))
            .max(Comparator.comparingDouble(memory -> rememberedChestItemScore(companion, memory, requestedTarget, requestedCategory)))
            .map(ChestMemory::position)
            .map(BlockPos::toImmutable)
            .orElse(null);
        if (bestRemembered != null) {
            return bestRemembered;
        }
        return findRememberedChestForCategory(companion, requestedCategory);
    }

    private BlockPos findRememberedChestForCategory(CompanionEntity companion, String requestedCategory) {
        String normalizedCategory = normalizeChestCategory(requestedCategory);
        if (companion == null || normalizedCategory.isBlank()) {
            return null;
        }
        BlockPos bestLocal = this.chestMemories.values().stream()
            .filter(memory -> matchesPreferredChestCategory(normalizedCategory, memory.category()))
            .filter(memory -> !isKnownFailedContainer(companion, memory.position()))
            .max(Comparator.comparingDouble(memory -> categoryChestScore(companion, memory, normalizedCategory)))
            .map(ChestMemory::position)
            .map(BlockPos::toImmutable)
            .orElse(null);
        if (bestLocal != null) {
            return bestLocal;
        }
        return companion.getMemorySystem().findKnownChestsByCategory(normalizedCategory, companion.getBlockPos(), CHEST_SEARCH_RADIUS * 2.0D).stream()
            .filter(pos -> !isKnownFailedContainer(companion, pos))
            .findFirst()
            .map(BlockPos::toImmutable)
            .orElse(null);
    }

    public BlockPos findNearestChest(CompanionEntity companion, BlockPos from, int radius) {
        if (companion == null || from == null || radius <= 0) {
            return null;
        }
        String preferredCategory = preferredChestCategoryForCarriedItems();
        BlockPos best = candidateChestPositions(companion, from, radius).stream()
            .filter(pos -> !isKnownFailedContainer(companion, pos))
            .max(Comparator.comparingDouble(pos -> chestScore(companion, from, pos, preferredCategory)))
            .orElse(null);
        if (best != null) {
            return best.toImmutable();
        }
        return null;
    }

    private List<BlockPos> candidateChestPositions(CompanionEntity companion, BlockPos from, int radius) {
        List<BlockPos> candidates = new ArrayList<>();
        String preferredCategory = preferredChestCategoryForCarriedItems();
        if (!preferredCategory.isBlank()) {
            candidates.addAll(companion.getMemorySystem().findKnownChestsByCategory(preferredCategory, from, radius));
        }
        companion.getMemorySystem().findNearestPointOfInterest("container", from, radius)
            .map(poi -> poi.position().toImmutable())
            .ifPresent(candidates::add);
        companion.getMemorySystem()
            .findNearestPointOfInterest("shelter", from, Math.max(radius, 24))
            .flatMap(shelter -> companion.getMemorySystem().findNearestPointOfInterest("container", shelter.position(), 10.0D))
            .map(poi -> poi.position().toImmutable())
            .ifPresent(candidates::add);
        for (BlockPos pos : BlockPos.iterate(from.add(-radius, -1, -radius), from.add(radius, 2, radius))) {
            BlockEntity blockEntity = companion.getWorld().getBlockEntity(pos);
            if (blockEntity instanceof ChestBlockEntity || blockEntity instanceof BarrelBlockEntity) {
                candidates.add(pos.toImmutable());
            }
        }
        List<BlockPos> deduplicated = new ArrayList<>();
        for (BlockPos candidate : candidates) {
            if (deduplicated.stream().noneMatch(candidate::equals)) {
                deduplicated.add(candidate);
            }
        }
        return deduplicated;
    }

    private double chestScore(CompanionEntity companion, BlockPos from, BlockPos pos, String preferredCategory) {
        BlockEntity blockEntity = companion.getWorld().getBlockEntity(pos);
        double score = 0.0D;
        ChestMemory remembered = this.chestMemories.get(pos.asLong());
        String rememberedCategory = rememberedChestCategory(companion, pos);
        if (blockEntity instanceof Inventory inventory) {
            score += countFreeSlots(inventory) * 1.5D;
            score += countMatchingCategorySlots(inventory, preferredCategory) * 4.0D;
            if (isAssignableChest(inventory, remembered)) {
                score += CHEST_EMPTY_ASSIGN_BONUS;
            }
        }
        if (remembered != null) {
            score += Math.min(6.0D, remembered.freeSlots() * CHEST_FRESHNESS_MULTIPLIER);
        }
        if (matchesPreferredChestCategory(preferredCategory, rememberedCategory)) {
            score += CHEST_CATEGORY_MATCH_BONUS;
        }
        if (isConflictingChestCategory(preferredCategory, rememberedCategory)) {
            score -= CHEST_CATEGORY_CONFLICT_PENALTY;
        }
        score -= Math.sqrt(from.getSquaredDistance(pos));
        return score;
    }

    private double rememberedChestItemScore(CompanionEntity companion, ChestMemory memory, String requestedTarget, String requestedCategory) {
        int requestedCount = memory.items().stream()
            .filter(item -> rememberedItemMatches(item.itemId(), requestedTarget))
            .mapToInt(ChestStackMemory::count)
            .sum();
        double distancePenalty = Math.sqrt(companion.getBlockPos().getSquaredDistance(memory.position()));
        double freshnessBias = Math.max(0.0D, 8.0D - ((companion.getWorld().getTime() - memory.lastSeenGameTime()) / 200.0D));
        double categoryBias = matchesPreferredChestCategory(requestedCategory, memory.category()) ? CHEST_CATEGORY_MATCH_BONUS : 0.0D;
        return requestedCount * 2.0D + freshnessBias + categoryBias - distancePenalty;
    }

    private double categoryChestScore(CompanionEntity companion, ChestMemory memory, String requestedCategory) {
        double distancePenalty = Math.sqrt(companion.getBlockPos().getSquaredDistance(memory.position()));
        double freshnessBias = Math.max(0.0D, 8.0D - ((companion.getWorld().getTime() - memory.lastSeenGameTime()) / 200.0D));
        int categoryCount = memory.items().stream()
            .filter(item -> matchesPreferredChestCategory(requestedCategory, classifyChestCategory(item.itemId())))
            .mapToInt(ChestStackMemory::count)
            .sum();
        return categoryCount * 0.5D + memory.freeSlots() * CHEST_FRESHNESS_MULTIPLIER + freshnessBias - distancePenalty;
    }

    private boolean rememberedItemMatches(String itemId, String requestedTarget) {
        if (itemId == null || requestedTarget == null || requestedTarget.isBlank()) {
            return false;
        }
        String normalizedItemId = itemId.toLowerCase(Locale.ROOT);
        String normalizedTarget = requestedTarget.toLowerCase(Locale.ROOT);
        return normalizedItemId.equals(normalizedTarget) || normalizedItemId.contains(normalizedTarget);
    }

    private int countFreeSlots(Inventory inventory) {
        int free = 0;
        for (int slot = 0; slot < inventory.size(); slot++) {
            if (inventory.getStack(slot).isEmpty()) {
                free++;
            }
        }
        return free;
    }

    private int countMatchingCategorySlots(Inventory inventory, String preferredCategory) {
        if (preferredCategory == null || preferredCategory.isBlank()) {
            return 0;
        }
        int matching = 0;
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (!stack.isEmpty() && preferredCategory.equals(classifyChestCategory(Registries.ITEM.getId(stack.getItem()).getPath()))) {
                matching++;
            }
        }
        return matching;
    }

    private void rememberChestContent(CompanionEntity companion, BlockPos chestPos, Inventory inventory, String hintedCategory) {
        if (companion == null || chestPos == null || inventory == null) {
            return;
        }
        List<ChestStackMemory> entries = new ArrayList<>();
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty()) {
                continue;
            }
            entries.add(new ChestStackMemory(Registries.ITEM.getId(stack.getItem()).getPath(), stack.getCount()));
        }
        entries.sort(Comparator.comparing(ChestStackMemory::itemId));
        String category = detectChestCategory(companion, chestPos, entries, countFreeSlots(inventory), hintedCategory);
        this.chestMemories.put(
            chestPos.asLong(),
            new ChestMemory(chestPos.toImmutable(), category, List.copyOf(entries), countFreeSlots(inventory), companion.getWorld().getTime())
        );
        trimChestMemories();
        companion.getMemorySystem().rememberPointOfInterest("container", category, chestPos, companion.getWorld().getTime());
        companion.getMemorySystem().rememberChestCategory(chestPos, category, companion.getWorld().getTime());
    }

    private void trimChestMemories() {
        while (this.chestMemories.size() > MAX_CHEST_MEMORIES) {
            Long oldestKey = this.chestMemories.entrySet().stream()
                .min(Comparator.comparingLong(entry -> entry.getValue().lastSeenGameTime()))
                .map(Map.Entry::getKey)
                .orElse(null);
            if (oldestKey == null) {
                return;
            }
            this.chestMemories.remove(oldestKey);
        }
    }

    private String detectChestCategory(CompanionEntity companion, BlockPos chestPos, List<ChestStackMemory> entries, int freeSlots, String hintedCategory) {
        String normalizedHint = normalizeChestCategory(hintedCategory);
        if (entries.isEmpty()) {
            if (!normalizedHint.isBlank()) {
                return normalizedHint;
            }
            String rememberedCategory = rememberedChestCategory(companion, chestPos);
            return rememberedCategory.isBlank() ? "misc" : rememberedCategory;
        }
        Map<String, Integer> categoryWeights = new LinkedHashMap<>();
        categoryWeights.put("combat", 0);
        categoryWeights.put("food", 0);
        categoryWeights.put("build", 0);
        categoryWeights.put("misc", 0);
        for (ChestStackMemory entry : entries) {
            String category = classifyChestCategory(entry.itemId());
            categoryWeights.merge(category, entry.count(), Integer::sum);
        }
        String detectedCategory = categoryWeights.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("misc");
        int hintedWeight = normalizedHint.isBlank() ? 0 : categoryWeights.getOrDefault(normalizedHint, 0);
        int detectedWeight = categoryWeights.getOrDefault(detectedCategory, 0);
        if (!normalizedHint.isBlank()
            && (hintedWeight >= detectedWeight || ("misc".equals(detectedCategory) && freeSlots >= ASSIGNABLE_CHEST_FREE_SLOT_THRESHOLD))) {
            return normalizedHint;
        }
        return detectedCategory;
    }

    private String classifyChestCategory(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return "misc";
        }
        String normalized = itemId.toLowerCase(Locale.ROOT);
        if (normalized.contains("sword")
            || normalized.contains("axe")
            || normalized.contains("pickaxe")
            || normalized.contains("shovel")
            || normalized.contains("bow")
            || normalized.contains("shield")
            || normalized.contains("helmet")
            || normalized.contains("chestplate")
            || normalized.contains("leggings")
            || normalized.contains("boots")) {
            return "combat";
        }
        if (normalized.contains("bread")
            || normalized.contains("beef")
            || normalized.contains("pork")
            || normalized.contains("chicken")
            || normalized.contains("mutton")
            || normalized.contains("rabbit")
            || normalized.contains("apple")
            || normalized.contains("carrot")
            || normalized.contains("potato")
            || normalized.contains("wheat")) {
            return "food";
        }
        if (normalized.contains("planks")
            || normalized.contains("log")
            || normalized.contains("cobblestone")
            || normalized.contains("stone")
            || normalized.contains("glass")
            || normalized.contains("sand")
            || normalized.contains("brick")
            || normalized.contains("barrel")
            || normalized.contains("chest")) {
            return "build";
        }
        return "misc";
    }

    private String preferredChestCategoryForCarriedItems() {
        String category = primaryCarriedCategory();
        if ("misc".equals(category) || "empty".equals(category)) {
            return "build";
        }
        return category;
    }

    private String resolveChestCategoryHint(String requestedTarget) {
        String requestedCategory = normalizeChestCategory(classifyChestCategory(requestedTarget));
        if (!requestedCategory.isBlank() && !"misc".equals(requestedCategory)) {
            return requestedCategory;
        }
        return normalizeChestCategory(preferredChestCategoryForCarriedItems());
    }

    private String normalizeChestCategory(String category) {
        if (category == null || category.isBlank() || "empty".equals(category)) {
            return "";
        }
        return category.toLowerCase(Locale.ROOT);
    }

    private String rememberedChestCategory(CompanionEntity companion, BlockPos pos) {
        if (pos == null) {
            return "";
        }
        ChestMemory remembered = this.chestMemories.get(pos.asLong());
        if (remembered != null) {
            return normalizeChestCategory(remembered.category());
        }
        if (companion == null) {
            return "";
        }
        return normalizeChestCategory(companion.getMemorySystem().findChestCategory(pos).orElse(""));
    }

    private boolean matchesPreferredChestCategory(String preferredCategory, String rememberedCategory) {
        return !normalizeChestCategory(preferredCategory).isBlank()
            && normalizeChestCategory(preferredCategory).equals(normalizeChestCategory(rememberedCategory));
    }

    private boolean isConflictingChestCategory(String preferredCategory, String rememberedCategory) {
        String normalizedPreferred = normalizeChestCategory(preferredCategory);
        String normalizedRemembered = normalizeChestCategory(rememberedCategory);
        if (normalizedPreferred.isBlank() || normalizedRemembered.isBlank()) {
            return false;
        }
        if ("misc".equals(normalizedRemembered)) {
            return false;
        }
        return !normalizedPreferred.equals(normalizedRemembered);
    }

    private boolean isAssignableChest(Inventory inventory, ChestMemory remembered) {
        if (inventory == null) {
            return false;
        }
        if (countFreeSlots(inventory) >= EMPTY_CHEST_FREE_SLOT_THRESHOLD) {
            return true;
        }
        if (remembered == null) {
            return false;
        }
        return remembered.items().isEmpty() || ("misc".equals(remembered.category()) && remembered.freeSlots() >= ASSIGNABLE_CHEST_FREE_SLOT_THRESHOLD);
    }

    private String chestCategorySummary() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (ChestMemory memory : this.chestMemories.values()) {
            counts.merge(memory.category(), 1, Integer::sum);
        }
        return counts.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
            .limit(MAX_CATEGORY_CHESTS)
            .map(entry -> entry.getKey() + "=" + entry.getValue())
            .reduce((left, right) -> left + "," + right)
            .orElse("none");
    }

    private Optional<String> preferredRememberedFoodTarget(CompanionEntity companion) {
        BlockPos rememberedFoodChest = findRememberedChestForCategory(companion, "food");
        if (rememberedFoodChest == null) {
            return Optional.empty();
        }
        ChestMemory memory = this.chestMemories.get(rememberedFoodChest.asLong());
        if (memory == null) {
            return Optional.empty();
        }
        return memory.items().stream()
            .map(ChestStackMemory::itemId)
            .filter(itemId -> "food".equals(classifyChestCategory(itemId)))
            .sorted(Comparator.comparingDouble(this::rememberedFoodPriority).reversed())
            .findFirst();
    }

    private double rememberedFoodPriority(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return 0.0D;
        }
        return switch (itemId.toLowerCase(Locale.ROOT)) {
            case "golden_carrot" -> 0.95D;
            case "cooked_beef" -> 0.90D;
            case "cooked_porkchop" -> 0.88D;
            case "cooked_chicken" -> 0.80D;
            case "bread" -> 0.70D;
            case "carrot" -> 0.50D;
            case "potato" -> 0.40D;
            default -> 0.20D;
        };
    }

    private String chestTopItemSummary() {
        return this.chestMemories.values().stream()
            .sorted(Comparator.comparingLong(ChestMemory::lastSeenGameTime).reversed())
            .limit(MAX_CATEGORY_CHESTS)
            .map(memory -> memory.category() + ":" + topRememberedItem(memory))
            .reduce((left, right) -> left + "," + right)
            .orElse("none");
    }

    private String storageDecisionSummary() {
        return this.lastStorageDecision.name().toLowerCase(Locale.ROOT)
            + ":" + (this.lastStorageCategory.isBlank() ? "-" : this.lastStorageCategory)
            + ":" + formatPos(this.lastStoragePos)
            + ":" + (this.lastStorageReason.isBlank() ? "-" : this.lastStorageReason);
    }

    private String topRememberedItem(ChestMemory memory) {
        if (memory == null || memory.items().isEmpty()) {
            return "-";
        }
        return memory.items().stream()
            .max(Comparator.comparingInt(ChestStackMemory::count).thenComparing(ChestStackMemory::itemId))
            .map(ChestStackMemory::itemId)
            .orElse("-");
    }

    private boolean shouldGather(CompanionEntity companion, ItemStack stack, String requestedQuery) {
        if (companion == null || stack == null || stack.isEmpty()) {
            return false;
        }
        String itemId = Registries.ITEM.getId(stack.getItem()).getPath();
        if (companion.getProhibitionRegistry().isProhibited("PICKUP", itemId)) {
            return false;
        }
        boolean requestedMatch = !requestedQuery.isBlank() && matchesRequestedDrop(requestedQuery, stack);
        boolean valuable = isValuableDrop(stack);
        boolean taughtPriority = hasGatherTeaching(companion, requestedQuery, itemId);
        double preferenceBias = gatherPreferenceBias(companion, requestedQuery, itemId);
        if (requestedMatch) {
            return true;
        }
        if (isJunkItem(stack) && !taughtPriority && preferenceBias <= 0.0D) {
            return false;
        }
        if (this.inventoryController.estimatedFreeCapacity() <= 2 && !valuable && !taughtPriority && preferenceBias < 0.2D) {
            return false;
        }
        if (!requestedQuery.isBlank()) {
            return taughtPriority || preferenceBias > 0.0D;
        }
        return valuable || taughtPriority || preferenceBias > 0.15D;
    }

    private boolean hasGatherTeaching(CompanionEntity companion, String requestedQuery, String itemId) {
        if (companion == null) {
            return false;
        }
        if (requestedQuery != null && !requestedQuery.isBlank() && !companion.getMemorySystem().findTeachings(requestedQuery).isEmpty()) {
            return true;
        }
        return itemId != null && !itemId.isBlank() && !companion.getMemorySystem().findTeachings(itemId).isEmpty();
    }

    private double gatherPreferenceBias(CompanionEntity companion, String requestedQuery, String itemId) {
        if (companion == null) {
            return 0.0D;
        }
        double queryBias = requestedQuery == null || requestedQuery.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue("gather.preference." + requestedQuery);
        double itemBias = itemId == null || itemId.isBlank()
            ? 0.0D
            : companion.getMemorySystem().getStrategyValue("gather.preference." + itemId);
        return Math.max(queryBias, itemBias);
    }

    private List<BlockPos> scanResources(CompanionEntity companion, BlockPos center, int radius, String requestedQuery) {
        if (companion == null || center == null || radius <= 0) {
            return List.of();
        }
        List<BlockPos> targets = new ArrayList<>();
        int verticalRadius = Math.max(3, Math.min(6, radius / 2));
        for (BlockPos pos : BlockPos.iterate(center.add(-radius, -verticalRadius, -radius), center.add(radius, verticalRadius, radius))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (matchesResource(requestedQuery, state) && canHarvest(companion, state)) {
                targets.add(pos.toImmutable());
            }
        }
        return optimizeGatherPath(companion, center, targets, requestedQuery);
    }

    private List<BlockPos> optimizeGatherPath(CompanionEntity companion, BlockPos origin, List<BlockPos> targets, String requestedQuery) {
        if (companion == null || origin == null || targets == null || targets.isEmpty()) {
            return List.of();
        }
        return targets.stream()
            .filter(pos -> pos != null)
            .distinct()
            .sorted(Comparator.comparingDouble((BlockPos pos) -> gatherTargetPriority(companion, origin, pos, requestedQuery)).reversed())
            .toList();
    }

    private double gatherTargetPriority(CompanionEntity companion, BlockPos origin, BlockPos target, String requestedQuery) {
        double distancePenalty = Math.sqrt(origin.getSquaredDistance(target));
        double ownerDistancePenalty = companion.getOwnerPlayer() == null ? 0.0D : Math.sqrt(companion.getOwnerPlayer().getBlockPos().getSquaredDistance(target)) * 0.15D;
        double dangerPenalty = companion.getMemorySystem().getDangerLevel(target) * GATHER_DANGER_RADIUS;
        double visitedPenalty = companion.getMemorySystem().hasVisited(target) ? 0.75D : 0.0D;
        ItemStack expected = resultFor(companion.getWorld().getBlockState(target));
        String itemId = expected.isEmpty() ? "" : Registries.ITEM.getId(expected.getItem()).getPath();
        double preferenceBias = gatherPreferenceBias(companion, requestedQuery, itemId) * 10.0D;
        double teachingBias = hasGatherTeaching(companion, requestedQuery, itemId) ? 6.0D : 0.0D;
        double frontierBias = this.lastVerifiedGatherOrigin != null && target.isWithinDistance(this.lastVerifiedGatherOrigin, 3.0D) ? 2.0D : 0.0D;
        return preferenceBias + teachingBias + frontierBias - distancePenalty - ownerDistancePenalty - dangerPenalty - visitedPenalty;
    }

    private void rememberFailedContainer(CompanionEntity companion, BlockPos containerPos, String label) {
        companion.getMemorySystem().rememberPointOfInterest("failed_container", label, containerPos, companion.getWorld().getTime());
    }

    private boolean isKnownFailedContainer(CompanionEntity companion, BlockPos pos) {
        long recentThreshold = companion.getWorld().getTime() - 1200L;
        return companion.getMemorySystem().snapshotPointsOfInterest().stream()
            .filter(poi -> "failed_container".equals(poi.kind()) && poi.lastSeenGameTime() >= recentThreshold)
            .anyMatch(poi -> poi.position().isWithinDistance(pos, 2.5D));
    }

    private void tickGatherIntegration(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        long currentTick = Math.max(0L, companion.getWorld().getTime());
        if (this.lastIntegrationTick != Long.MIN_VALUE && currentTick - this.lastIntegrationTick < GATHER_INTEGRATION_INTERVAL) {
            return;
        }
        this.lastIntegrationTick = currentTick;
        refreshMiningSurfaceStatus(companion);

        String farmAnimalStatus = linkFarmToAnimal(currentTick);
        String farmTradeStatus = linkFarmToTrade(currentTick);
        String animalTradeStatus = linkAnimalToTrade(currentTick);
        String utilityFarmStatus = linkUtilityToFarm(currentTick);
        this.lastPriorityStatus = arbitratePriority(companion, currentTick, farmAnimalStatus, farmTradeStatus, animalTradeStatus, utilityFarmStatus);
        refreshAdvancedGatherStatuses(companion, currentTick);

        if (this.lastDashboardTick == Long.MIN_VALUE || currentTick - this.lastDashboardTick >= GATHER_DASHBOARD_INTERVAL) {
            this.cachedResourceDashboard = buildResourceDashboard(currentTick, farmAnimalStatus, farmTradeStatus, animalTradeStatus, utilityFarmStatus);
            this.lastDashboardTick = currentTick;
        }

        trackSystemErrors(farmAnimalStatus, farmTradeStatus, animalTradeStatus, utilityFarmStatus);

        if (this.lastEventTick == Long.MIN_VALUE || currentTick - this.lastEventTick >= GATHER_EVENT_INTERVAL) {
            this.lastIntegratedEvent = processSystemEvents(
                companion,
                currentTick,
                farmAnimalStatus,
                farmTradeStatus,
                animalTradeStatus,
                utilityFarmStatus
            );
            this.lastEventTick = currentTick;
        }

        if (this.lastHealthTick == Long.MIN_VALUE || currentTick - this.lastHealthTick >= GATHER_HEALTH_INTERVAL) {
            this.lastSystemHealthStatus = getSystemHealthStatus(currentTick);
            this.lastHealthTick = currentTick;
        }

        try {
            tickAutoRestock(companion, currentTick);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("AutoRestockController tick error: {}", e.getMessage());
        }

        feedLearningSystem(companion, currentTick);
        refreshV6LearningStatus(companion, this.currentTask == null ? primaryCarriedCategory() : this.currentTask.resourceQuery());
        this.gatherLearningOrchestrator.tick(companion, currentTick, this.cachedResourceDashboard, this.currentTask == null ? primaryCarriedCategory() : this.currentTask.resourceQuery());
        syncV6LearningSnapshot();
        this.lastIntegratedEmotion = feedEmotionSystem(companion, currentTick);
        this.lastIntegratedReport = generateIntegratedReport(
            currentTick,
            farmAnimalStatus,
            farmTradeStatus,
            animalTradeStatus,
            utilityFarmStatus
        );
    }

    private void tickAutoRestock(CompanionEntity companion, long currentTick) {
        if (this.currentTask == null || this.inventoryController == null) {
            return;
        }
        String query = this.currentTask.resourceQuery();
        if (query == null || query.isBlank()) {
            return;
        }
        int currentCount = this.inventoryController.countMatchingTarget(query);
        if (currentCount > 0) {
            return;
        }
        List<BlockPos> knownChests = this.chestMemories.values().stream()
            .map(ChestMemory::position)
            .filter(pos -> pos != null)
            .toList();
        if (knownChests.isEmpty()) {
            return;
        }
        int neededCount = Math.max(1, companion.getBehaviorSettings().getRequestedResourceAmount());
        AutoRestockController.RestockPlan plan = this.autoRestockController.planRestock(
            query,
            neededCount,
            knownChests
        );
        if (plan.chestPos() != null) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(plan.statusCode());
        }
    }

    private String linkFarmToAnimal(long currentTick) {
        if (this.farmingTaskController == null || this.animalTaskController == null) {
            return "gather:link:farm_animal=missing";
        }
        Map<String, Object> farmStats = this.farmingTaskController.getFarmStats(currentTick);
        Map<String, Object> animalStats = this.animalTaskController.getAnimalStats(currentTick);
        Map<String, String> animalContext = this.animalTaskController.getAnimalContextForDialogue();
        int totalHarvest = asInt(farmStats.get("total_harvest"));
        int trackedProducts = sumIntMap(animalStats.get("products"));
        String animalHealth = animalContext.getOrDefault("health", "animal:health:state=unknown");
        if (containsRiskToken(animalHealth) && totalHarvest <= 0) {
            return "gather:link:farm_animal=feed_pressure:harvest=0";
        }
        if (trackedProducts > 0 && totalHarvest > 0) {
            return "gather:link:farm_animal=productive:harvest=" + totalHarvest + ":products=" + trackedProducts;
        }
        return "gather:link:farm_animal=stable:harvest=" + totalHarvest + ":products=" + trackedProducts;
    }

    private String linkFarmToTrade(long currentTick) {
        if (this.farmingTaskController == null || this.tradeTaskController == null) {
            return "gather:link:farm_trade=missing";
        }
        Map<String, Object> farmStats = this.farmingTaskController.getFarmStats(currentTick);
        Map<String, String> tradeContext = this.tradeTaskController.getTradeContextForDialogue();
        int harvest = asInt(farmStats.get("total_harvest"));
        int balance = asInt(tradeContext.get("balance"));
        String recovery = tradeContext.getOrDefault("recovery", "trade:recovery:action=none");
        if (containsRiskToken(recovery) && harvest > 0) {
            return "gather:link:farm_trade=resupply_ready:harvest=" + harvest + ":balance=" + balance;
        }
        if (balance <= 0 && harvest > 0) {
            return "gather:link:farm_trade=export_pressure:harvest=" + harvest + ":balance=" + balance;
        }
        return "gather:link:farm_trade=stable:harvest=" + harvest + ":balance=" + balance;
    }

    private String linkAnimalToTrade(long currentTick) {
        if (this.animalTaskController == null || this.tradeTaskController == null) {
            return "gather:link:animal_trade=missing";
        }
        Map<String, Object> animalStats = this.animalTaskController.getAnimalStats(currentTick);
        Map<String, String> tradeContext = this.tradeTaskController.getTradeContextForDialogue();
        int products = sumIntMap(animalStats.get("products"));
        String tradeHealth = tradeContext.getOrDefault("health", "trade:health:state=unknown");
        if (containsRiskToken(tradeHealth) && products <= 0) {
            return "gather:link:animal_trade=supply_risk:products=0";
        }
        if (products > 0) {
            return "gather:link:animal_trade=stock_ready:products=" + products + ":state=" + tradeContext.getOrDefault("state", "idle");
        }
        return "gather:link:animal_trade=stable:products=0";
    }

    private String linkUtilityToFarm(long currentTick) {
        if (this.utilityTaskController == null || this.farmingTaskController == null) {
            return "gather:link:utility_farm=missing";
        }
        Map<String, String> utilityContext = this.utilityTaskController.getUtilityContextForDialogue(currentTick);
        Map<String, String> farmContext = this.farmingTaskController.getFarmContextForDialogue();
        String utilityHealth = utilityContext.getOrDefault("utility_health", "utility:health=unknown");
        String farmHealth = farmContext.getOrDefault("health", "farm:health:state=unknown");
        if (containsRiskToken(utilityHealth) || containsRiskToken(farmHealth)) {
            return "gather:link:utility_farm=maintenance:utility=" + sanitizeStatusFragment(utilityHealth)
                + ":farm=" + sanitizeStatusFragment(farmHealth);
        }
        return "gather:link:utility_farm=stable:torch=" + sanitizeStatusFragment(utilityContext.getOrDefault("torch_stock", "0"));
    }

    private String arbitratePriority(
        CompanionEntity companion,
        long currentTick,
        String farmAnimalStatus,
        String farmTradeStatus,
        String animalTradeStatus,
        String utilityFarmStatus
    ) {
        Map<String, Object> dashboard = buildResourceDashboard(currentTick, farmAnimalStatus, farmTradeStatus, animalTradeStatus, utilityFarmStatus);
        String farmHealth = stringValue(dashboard.get("farm_health"));
        String animalHealth = stringValue(dashboard.get("animal_health"));
        String tradeHealth = stringValue(dashboard.get("trade_health"));
        String utilityHealth = stringValue(dashboard.get("utility_health"));
        String survivalHealth = stringValue(dashboard.get("survival_health"));
        String focus = "gather";
        if (containsRiskToken(survivalHealth) || containsRiskToken(utilityHealth)) {
            focus = "survival";
        } else if (containsRiskToken(animalHealth)) {
            focus = "animals";
        } else if (containsRiskToken(farmHealth)) {
            focus = "farming";
        } else if (containsRiskToken(tradeHealth)) {
            focus = "trade";
        } else if (this.currentTask != null && !this.currentTask.resourceQuery().isBlank()) {
            focus = this.currentTask.resourceQuery();
        }
        String status = "gather:priority:focus=" + sanitizeStatusFragment(focus)
            + ":task=" + sanitizeStatusFragment(this.currentTask == null ? "idle" : this.currentTask.resourceQuery())
            + ":paused=" + this.gatherPaused;
        if (companion != null
            && (companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.OBSERVE_WORLD
            || companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.FOLLOW_PLAYER)) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(status);
        }
        return status;
    }

    public Map<String, Object> getResourceDashboard(long currentTick) {
        long resolvedTick = Math.max(0L, currentTick);
        if (!this.cachedResourceDashboard.isEmpty() && resolvedTick - this.lastDashboardTick < GATHER_DASHBOARD_INTERVAL) {
            return this.cachedResourceDashboard;
        }
        this.cachedResourceDashboard = buildResourceDashboard(
            resolvedTick,
            linkFarmToAnimal(resolvedTick),
            linkFarmToTrade(resolvedTick),
            linkAnimalToTrade(resolvedTick),
            linkUtilityToFarm(resolvedTick)
        );
        this.lastDashboardTick = resolvedTick;
        return this.cachedResourceDashboard;
    }

    private Map<String, Object> buildResourceDashboard(
        long currentTick,
        String farmAnimalStatus,
        String farmTradeStatus,
        String animalTradeStatus,
        String utilityFarmStatus
    ) {
        Map<String, Object> dashboard = new LinkedHashMap<>();
        Map<String, Object> farmStats = this.farmingTaskController == null ? Map.of() : this.farmingTaskController.getFarmStats(currentTick);
        Map<String, Object> animalStats = this.animalTaskController == null ? Map.of() : this.animalTaskController.getAnimalStats(currentTick);
        Map<String, Object> tradeStats = this.tradeTaskController == null ? Map.of() : this.tradeTaskController.getTradeStats(currentTick);
        Map<String, Object> utilityStats = this.utilityTaskController == null ? Map.of() : this.utilityTaskController.getUtilityStats(currentTick);
        Map<String, Object> survivalStats = this.utilityTaskController == null ? Map.of() : this.utilityTaskController.getSurvivalStats(currentTick);
        Map<String, String> farmContext = this.farmingTaskController == null ? Map.of() : this.farmingTaskController.getFarmContextForDialogue();
        Map<String, String> animalContext = this.animalTaskController == null ? Map.of() : this.animalTaskController.getAnimalContextForDialogue();
        Map<String, String> tradeContext = this.tradeTaskController == null ? Map.of() : this.tradeTaskController.getTradeContextForDialogue();
        Map<String, String> utilityContext = this.utilityTaskController == null ? Map.of() : this.utilityTaskController.getUtilityContextForDialogue(currentTick);
        dashboard.put("farm_stats", new LinkedHashMap<>(farmStats));
        dashboard.put("animal_stats", new LinkedHashMap<>(animalStats));
        dashboard.put("trade_stats", new LinkedHashMap<>(tradeStats));
        dashboard.put("utility_stats", new LinkedHashMap<>(utilityStats));
        dashboard.put("survival_stats", new LinkedHashMap<>(survivalStats));
        dashboard.put("farm_context", new LinkedHashMap<>(farmContext));
        dashboard.put("animal_context", new LinkedHashMap<>(animalContext));
        dashboard.put("trade_context", new LinkedHashMap<>(tradeContext));
        dashboard.put("utility_context", new LinkedHashMap<>(utilityContext));
        dashboard.put("inventory_items", this.inventoryController.snapshotStoredItemCounts());
        dashboard.put("inventory_summary", this.inventoryController.summary());
        dashboard.put("farm_health", farmContext.getOrDefault("health", "farm:health:state=unknown"));
        dashboard.put("animal_health", animalContext.getOrDefault("health", "animal:health:state=unknown"));
        dashboard.put("trade_health", tradeContext.getOrDefault("health", "trade:health:state=unknown"));
        dashboard.put("utility_health", utilityContext.getOrDefault("utility_health", "utility:health=unknown"));
        dashboard.put("survival_health", stringValue(survivalStats.get("last_health")));
        dashboard.put("farm_animal", farmAnimalStatus);
        dashboard.put("farm_trade", farmTradeStatus);
        dashboard.put("animal_trade", animalTradeStatus);
        dashboard.put("utility_farm", utilityFarmStatus);
        dashboard.put("priority", this.lastPriorityStatus);
        dashboard.put("event", this.lastIntegratedEvent);
        dashboard.put("emotion", this.lastIntegratedEmotion);
        dashboard.put("health", this.lastSystemHealthStatus);
        dashboard.put("mining_vein", this.lastMiningVeinStatus);
        dashboard.put("mining_depth", this.lastMiningDepthStatus);
        dashboard.put("mining_torch", this.lastMiningTorchStatus);
        dashboard.put("mining_safety", this.lastMiningSafetyStatus);
        dashboard.put("mining_tool", this.lastMiningToolStatus);
        dashboard.put("mining_ore", this.lastMiningOreStatus);
        dashboard.put("mining_strip", this.lastMiningStripMineStatus);
        dashboard.put("mining_branch", this.lastMiningBranchStatus);
        dashboard.put("mining_cave", this.lastMiningCaveStatus);
        dashboard.put("mining_return", this.lastMiningReturnStatus);
        dashboard.put("mining_inventory", this.lastMiningInventoryStatus);
        dashboard.put("mining_lava", this.lastMiningLavaStatus);
        dashboard.put("mining_gravel", this.lastMiningGravelStatus);
        dashboard.put("mining_water", this.lastMiningWaterStatus);
        dashboard.put("mining_xp", this.lastMiningXpStatus);
        dashboard.put("mining_efficiency", this.lastMiningEfficiencyStatus);
        dashboard.put("mining_fortune", this.lastMiningFortuneStatus);
        dashboard.put("mining_silk_touch", this.lastMiningSilkTouchStatus);
        dashboard.put("mining_estimate", this.lastMiningResourceEstimateStatus);
        dashboard.put("mining_danger", this.lastMiningDangerZoneStatus);
        dashboard.put("mining_chunk", this.lastMiningChunkStatus);
        dashboard.put("mining_progress", this.lastMiningProgressStatus);
        dashboard.put("mining_smelt", this.lastMiningAutoSmeltStatus);
        dashboard.put("mining_netherite", this.lastMiningNetheriteStatus);
        dashboard.put("mining_diamond", this.lastMiningDiamondStatus);
        this.advancedMiningStatuses.forEach(dashboard::put);
        this.advancedGatherStatuses.forEach(dashboard::put);
        return Map.copyOf(dashboard);
    }

    private String processSystemEvents(
        CompanionEntity companion,
        long currentTick,
        String farmAnimalStatus,
        String farmTradeStatus,
        String animalTradeStatus,
        String utilityFarmStatus
    ) {
        String eventCode = firstNonBlank(
            riskEventCode("farm_animal", farmAnimalStatus),
            riskEventCode("farm_trade", farmTradeStatus),
            riskEventCode("animal_trade", animalTradeStatus),
            riskEventCode("utility_farm", utilityFarmStatus),
            "gather:event:type=systems_synced:focus=" + sanitizeStatusFragment(priorityFocusFromStatus(this.lastPriorityStatus))
        );
        if (companion != null && !eventCode.equals(this.lastIntegratedEvent)) {
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                eventCode,
                containsRiskToken(eventCode) ? 2 : 1,
                currentTick,
                companion.getBlockPos()
            );
        }
        return eventCode;
    }

    private void trackSystemErrors(String farmAnimalStatus, String farmTradeStatus, String animalTradeStatus, String utilityFarmStatus) {
        trackSystemError("farm_animal", farmAnimalStatus);
        trackSystemError("farm_trade", farmTradeStatus);
        trackSystemError("animal_trade", animalTradeStatus);
        trackSystemError("utility_farm", utilityFarmStatus);
    }

    private void trackSystemError(String key, String status) {
        if (key == null || key.isBlank()) {
            return;
        }
        if (containsRiskToken(status)) {
            this.crossSystemErrorCounts.merge(key, 1, Integer::sum);
            return;
        }
        if (this.crossSystemErrorCounts.containsKey(key)) {
            this.crossSystemErrorCounts.put(key, Math.max(0, this.crossSystemErrorCounts.get(key) - 1));
        }
    }

    private String getSystemHealthStatus(long currentTick) {
        int totalErrors = this.crossSystemErrorCounts.values().stream().mapToInt(Integer::intValue).sum();
        int missingControllers = 0;
        if (this.farmingTaskController == null) {
            missingControllers++;
        }
        if (this.animalTaskController == null) {
            missingControllers++;
        }
        if (this.tradeTaskController == null) {
            missingControllers++;
        }
        if (this.utilityTaskController == null) {
            missingControllers++;
        }
        String grade = missingControllers > 0 || totalErrors >= 6 ? "degraded" : totalErrors > 0 ? "watch" : "stable";
        return "gather:systems:health=" + grade
            + ":errors=" + totalErrors
            + ":missing=" + missingControllers
            + ":tick=" + Math.max(0L, currentTick);
    }

    private void feedLearningSystem(CompanionEntity companion, long currentTick) {
        if (companion == null) {
            return;
        }
        Map<String, Object> dashboard = getResourceDashboard(currentTick);
        int harvest = asInt(nestedMapValue(dashboard.get("farm_stats"), "total_harvest"));
        int products = sumIntMap(nestedMapValue(dashboard.get("animal_stats"), "products"));
        int balance = asInt(nestedMapValue(dashboard.get("trade_context"), "balance"));
        String utilityHealth = stringValue(dashboard.get("utility_health"));
        if (harvest > 0 && products >= 0) {
            companion.getMemorySystem().recordStrategyValue(
                "gather.integration.feed_chain",
                0.10D,
                currentTick,
                companion.getBlockPos(),
                "gather:learning:feed_chain:harvest=" + harvest + ":products=" + products
            );
        }
        if (harvest > 16 && balance <= 0) {
            companion.getMemorySystem().recordStrategyValue(
                "gather.integration.trade_supply",
                0.15D,
                currentTick,
                companion.getBlockPos(),
                "gather:learning:trade_supply:harvest=" + harvest + ":balance=" + balance
            );
        }
        if (containsRiskToken(utilityHealth)) {
            companion.getMemorySystem().recordStrategyValue(
                "gather.integration.utility_watch",
                -0.10D,
                currentTick,
                companion.getBlockPos(),
                "gather:learning:utility_watch:status=" + sanitizeStatusFragment(utilityHealth)
            );
        }
    }

    private String feedEmotionSystem(CompanionEntity companion, long currentTick) {
        String emotionCode = "gather:emotion=calm";
        EmotionState emotionState = EmotionState.CALM;
        if (containsRiskToken(this.lastSystemHealthStatus) || "survival".equals(priorityFocusFromStatus(this.lastPriorityStatus))) {
            emotionState = EmotionState.ALERT;
            emotionCode = "gather:emotion=alert";
        } else if (this.currentTask != null && !this.currentTask.resourceQuery().isBlank()) {
            emotionState = EmotionState.HAPPY;
            emotionCode = "gather:emotion=focused";
        } else if (!this.cachedResourceDashboard.isEmpty() && asInt(nestedMapValue(this.cachedResourceDashboard.get("farm_stats"), "total_harvest")) >= 32) {
            emotionState = EmotionState.HAPPY;
            emotionCode = "gather:emotion=proud";
        }
        if (companion != null) {
            companion.getEmotionController().requestTransition(emotionState, "gather_integration", currentTick);
        }
        return emotionCode;
    }

    private String generateIntegratedReport(
        long currentTick,
        String farmAnimalStatus,
        String farmTradeStatus,
        String animalTradeStatus,
        String utilityFarmStatus
    ) {
        return "gather:integrated"
            + ":tick=" + Math.max(0L, currentTick)
            + ":priority=" + sanitizeStatusFragment(priorityFocusFromStatus(this.lastPriorityStatus))
            + ":health=" + sanitizeStatusFragment(this.lastSystemHealthStatus)
            + ":event=" + sanitizeStatusFragment(this.lastIntegratedEvent)
            + ":farm_animal=" + sanitizeStatusFragment(farmAnimalStatus)
            + ":farm_trade=" + sanitizeStatusFragment(farmTradeStatus)
            + ":animal_trade=" + sanitizeStatusFragment(animalTradeStatus)
            + ":utility_farm=" + sanitizeStatusFragment(utilityFarmStatus);
    }

    public Map<String, String> getGatherContextForDialogue(long currentTick) {
        Map<String, Object> dashboard = getResourceDashboard(currentTick);
        Map<String, String> context = new LinkedHashMap<>();
        context.put("gather_status", firstNonBlank(this.lastIntegratedReport, "gather:integrated:state=idle"));
        context.put("gather_priority", firstNonBlank(this.lastPriorityStatus, "gather:priority:focus=gather"));
        context.put("gather_event", firstNonBlank(this.lastIntegratedEvent, "gather:event:type=none"));
        context.put("gather_emotion", firstNonBlank(this.lastIntegratedEmotion, "gather:emotion=calm"));
        context.put("gather_health", firstNonBlank(this.lastSystemHealthStatus, "gather:systems:health=stable"));
        context.put("farm_health", stringValue(dashboard.get("farm_health")));
        context.put("animal_health", stringValue(dashboard.get("animal_health")));
        context.put("trade_health", stringValue(dashboard.get("trade_health")));
        context.put("utility_health", stringValue(dashboard.get("utility_health")));
        context.put("survival_health", stringValue(dashboard.get("survival_health")));
        context.put("learning_skill", this.lastSkillLibraryStatus);
        context.put("learning_curriculum", this.lastCurriculumStatus);
        context.put("learning_verification", this.lastVerificationStatus);
        context.put("learning_codegen", this.lastCodegenStatus);
        context.put("learning_crossdomain", this.lastCrossDomainStatus);
        context.put("learning_adaptation", this.lastAdaptationStatus);
        context.put("mining_vein", this.lastMiningVeinStatus);
        context.put("mining_depth", this.lastMiningDepthStatus);
        context.put("mining_torch", this.lastMiningTorchStatus);
        context.put("mining_safety", this.lastMiningSafetyStatus);
        context.put("mining_tool", this.lastMiningToolStatus);
        context.put("mining_ore", this.lastMiningOreStatus);
        context.put("mining_strip", this.lastMiningStripMineStatus);
        context.put("mining_branch", this.lastMiningBranchStatus);
        context.put("mining_cave", this.lastMiningCaveStatus);
        context.put("mining_return", this.lastMiningReturnStatus);
        context.put("mining_inventory", this.lastMiningInventoryStatus);
        context.put("mining_lava", this.lastMiningLavaStatus);
        context.put("mining_gravel", this.lastMiningGravelStatus);
        context.put("mining_water", this.lastMiningWaterStatus);
        context.put("mining_xp", this.lastMiningXpStatus);
        context.put("mining_efficiency", this.lastMiningEfficiencyStatus);
        context.put("mining_fortune", this.lastMiningFortuneStatus);
        context.put("mining_silk_touch", this.lastMiningSilkTouchStatus);
        context.put("mining_estimate", this.lastMiningResourceEstimateStatus);
        context.put("mining_danger", this.lastMiningDangerZoneStatus);
        context.put("mining_chunk", this.lastMiningChunkStatus);
        context.put("mining_progress", this.lastMiningProgressStatus);
        context.put("mining_smelt", this.lastMiningAutoSmeltStatus);
        context.put("mining_netherite", this.lastMiningNetheriteStatus);
        context.put("mining_diamond", this.lastMiningDiamondStatus);
        this.advancedMiningStatuses.forEach(context::put);
        this.advancedGatherStatuses.forEach(context::put);
        return Map.copyOf(context);
    }

    public Map<String, String> getGatherContextForDialogue() {
        return getGatherContextForDialogue(this.lastIntegrationTick == Long.MIN_VALUE ? 0L : this.lastIntegrationTick);
    }

    private void refreshV6LearningStatus(CompanionEntity companion, String query) {
        if (companion == null) {
            return;
        }
        LearningSystemManager learningSystemManager = companion.getLearningSystemManager();
        if (learningSystemManager != null) {
            this.lastSkillLibraryStatus = firstNonBlank(
                learningSystemManager.skillLibrary().statusSnapshot().get("learning_skill_last_execute"),
                learningSystemManager.skillLibrary().statusSnapshot().get("learning_skill_top"),
                companion.getMemorySystem().getSkillLibraryReport()
            );
            this.lastCurriculumStatus = firstNonBlank(
                learningSystemManager.curriculumEngine().contextSnapshot().get("learning_curriculum_progress"),
                learningSystemManager.curriculumEngine().contextSnapshot().get("learning_curriculum_goal"),
                companion.getMemorySystem().getCurriculumReport("gather", companion.getWorld().getTime())
            );
            this.lastVerificationStatus = firstNonBlank(
                learningSystemManager.verificationEngine().lastStatus(),
                this.lastVerificationStatus
            );
            this.lastCodegenStatus = firstNonBlank(
                learningSystemManager.codeGenerationEngine().lastStatus(),
                companion.getMemorySystem().getGeneratedCodeReport()
            );
        } else {
            this.lastSkillLibraryStatus = companion.getMemorySystem().getSkillLibraryReport();
            this.lastCurriculumStatus = companion.getMemorySystem().getCurriculumReport("gather", companion.getWorld().getTime());
            this.lastCodegenStatus = companion.getMemorySystem().getGeneratedCodeReport();
        }
        if (query != null && !query.isBlank()) {
            companion.getMemorySystem().registerLearnedSkill(
                currentGatherSkillName(query),
                "gather",
                currentGatherSkillDescriptionCode(query),
                "gather",
                companion.getWorld().getTime(),
                new java.util.LinkedHashSet<>(java.util.List.of(query, primaryCarriedCategory()))
            );
        }
    }

    private void syncV6LearningSnapshot() {
        Map<String, String> snapshot = this.gatherLearningOrchestrator.snapshot();
        this.lastSkillLibraryStatus = firstNonBlank(snapshot.get("gather_learning_skill"), this.lastSkillLibraryStatus);
        this.lastCurriculumStatus = firstNonBlank(snapshot.get("curriculum_status"), snapshot.get("gather_learning_curriculum"), this.lastCurriculumStatus);
        this.lastVerificationStatus = firstNonBlank(snapshot.get("gather_verification_status"), snapshot.get("gather_learning_verification"), this.lastVerificationStatus);
        this.lastCodegenStatus = firstNonBlank(snapshot.get("gather_codegen_status"), snapshot.get("gather_learning_codegen"), this.lastCodegenStatus);
        this.lastCrossDomainStatus = firstNonBlank(snapshot.get("gather_crossdomain_status"), snapshot.get("gather_learning_crossdomain"), this.lastCrossDomainStatus);
        this.lastAdaptationStatus = firstNonBlank(snapshot.get("gather_adaptation_status"), snapshot.get("gather_learning_adaptation"), this.lastAdaptationStatus);
    }

    private String currentGatherSkillName(String query) {
        String normalizedQuery = normalizeResourceQuery(query == null || query.isBlank() ? primaryCarriedCategory() : query);
        return "gather_" + normalizedQuery + "_" + primaryCarriedCategory();
    }

    private String currentGatherSkillDescriptionCode(String query) {
        return "gather:skill:query=" + normalizeResourceQuery(query == null || query.isBlank() ? primaryCarriedCategory() : query)
            + ":carry=" + primaryCarriedCategory()
            + ":stored=" + this.containerStoreCount
            + ":retrieved=" + this.containerRetrieveCount
            + ":collected=" + this.totalItemsCollected;
    }

    private String currentGatherGeneratedCode(String query) {
        return "gather_generated:query=" + normalizeResourceQuery(query == null || query.isBlank() ? primaryCarriedCategory() : query)
            + ":carry=" + primaryCarriedCategory()
            + ":storage=" + storageDecisionSummary()
            + ":stats=" + sanitizeStatusFragment(getGatherStats());
    }

    private static String riskEventCode(String key, String status) {
        if (!containsRiskToken(status)) {
            return "";
        }
        return "gather:event:type=" + sanitizeStatusFragment(key) + ":status=" + sanitizeStatusFragment(status);
    }

    private static boolean containsRiskToken(String status) {
        if (status == null || status.isBlank()) {
            return false;
        }
        String normalized = status.toLowerCase(Locale.ROOT);
        return normalized.contains("degraded")
            || normalized.contains("watch")
            || normalized.contains("error")
            || normalized.contains("failure")
            || normalized.contains("unsafe")
            || normalized.contains("missing")
            || normalized.contains("risk")
            || normalized.contains("pressure");
    }

    private static int asInt(Object value) {
        if (value instanceof Number number) {
            return (int) Math.round(number.doubleValue());
        }
        if (value instanceof String string) {
            try {
                return Integer.parseInt(string);
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        if (value instanceof Map<?, ?> map) {
            return map.size();
        }
        return 0;
    }

    private static int sumIntMap(Object value) {
        if (!(value instanceof Map<?, ?> map)) {
            return 0;
        }
        int total = 0;
        for (Object entryValue : map.values()) {
            total += asInt(entryValue);
        }
        return total;
    }

    private static Object nestedMapValue(Object value, String key) {
        if (!(value instanceof Map<?, ?> map) || key == null || key.isBlank()) {
            return null;
        }
        return map.get(key);
    }

    private static String priorityFocusFromStatus(String status) {
        if (status == null || status.isBlank()) {
            return "gather";
        }
        int marker = status.indexOf(":focus=");
        if (marker < 0) {
            return "gather";
        }
        int start = marker + 7;
        int end = status.indexOf(':', start);
        return end < 0 ? status.substring(start) : status.substring(start, end);
    }

    private static String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    private static String sanitizeStatusFragment(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        String normalized = value.toLowerCase(Locale.ROOT);
        StringBuilder builder = new StringBuilder();
        for (int index = 0; index < normalized.length(); index++) {
            char character = normalized.charAt(index);
            if ((character >= 'a' && character <= 'z')
                || (character >= '0' && character <= '9')
                || character == ':'
                || character == '='
                || character == '_'
                || character == '-'
                || character == '.') {
                builder.append(character);
            } else {
                builder.append('_');
            }
        }
        return builder.toString();
    }

    private static String joinStatusMap(Map<String, String> statuses) {
        if (statuses == null || statuses.isEmpty()) {
            return "none";
        }
        return statuses.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(entry -> entry.getKey() + "=" + sanitizeStatusFragment(entry.getValue()))
            .reduce((left, right) -> left + "," + right)
            .orElse("none");
    }

    private static NbtCompound toStatusNbt(Map<String, String> statuses) {
        NbtCompound nbt = new NbtCompound();
        if (statuses == null) {
            return nbt;
        }
        for (Map.Entry<String, String> entry : statuses.entrySet()) {
            if (entry.getKey() == null || entry.getKey().isBlank()) {
                continue;
            }
            nbt.putString(entry.getKey(), firstNonBlank(entry.getValue(), ""));
        }
        return nbt;
    }

    private static void readStatusNbt(NbtCompound nbt, Map<String, String> target) {
        target.clear();
        if (nbt == null) {
            return;
        }
        for (String key : nbt.getKeys()) {
            target.put(key, nbt.getString(key));
        }
    }

    public String getGatherStats() {
        StringJoiner joiner = new StringJoiner(",");
        this.gatheredItemCounts.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey))
            .limit(5)
            .forEach(entry -> joiner.add(entry.getKey() + "=" + entry.getValue()));
        String top = joiner.length() == 0 ? "none" : joiner.toString();
        return "collected=" + this.totalItemsCollected
            + ";types=" + this.gatheredItemCounts.size()
            + ";stored=" + this.containerStoreCount
            + ";retrieved=" + this.containerRetrieveCount
            + ";top=" + top;
    }

    public String buildGatherContext() {
        return "task=" + (this.currentTask == null ? "idle" : this.currentTask.resourceQuery())
            + ";paused=" + this.gatherPaused
            + ";pause_reason=" + (this.gatherPauseReason.isBlank() ? "-" : this.gatherPauseReason)
            + ";owner_support=" + (this.lastOwnerSupportTarget.isBlank() ? "-" : this.lastOwnerSupportTarget)
            + ";priority=" + this.lastPriorityStatus
            + ";system_health=" + this.lastSystemHealthStatus
            + ";system_event=" + this.lastIntegratedEvent
            + ";system_emotion=" + this.lastIntegratedEmotion
            + ";skill_library=" + this.lastSkillLibraryStatus
            + ";curriculum=" + this.lastCurriculumStatus
            + ";verification=" + this.lastVerificationStatus
            + ";codegen=" + this.lastCodegenStatus
            + ";crossdomain=" + this.lastCrossDomainStatus
            + ";adaptation=" + this.lastAdaptationStatus
            + ";mining_vein=" + this.lastMiningVeinStatus
            + ";mining_depth=" + this.lastMiningDepthStatus
            + ";mining_torch=" + this.lastMiningTorchStatus
            + ";mining_safety=" + this.lastMiningSafetyStatus
            + ";mining_tool=" + this.lastMiningToolStatus
            + ";mining_ore=" + this.lastMiningOreStatus
            + ";mining_strip=" + this.lastMiningStripMineStatus
            + ";mining_branch=" + this.lastMiningBranchStatus
            + ";mining_cave=" + this.lastMiningCaveStatus
            + ";mining_return=" + this.lastMiningReturnStatus
            + ";mining_inventory=" + this.lastMiningInventoryStatus
            + ";mining_lava=" + this.lastMiningLavaStatus
            + ";mining_gravel=" + this.lastMiningGravelStatus
            + ";mining_water=" + this.lastMiningWaterStatus
            + ";mining_xp=" + this.lastMiningXpStatus
            + ";mining_efficiency=" + this.lastMiningEfficiencyStatus
            + ";mining_fortune=" + this.lastMiningFortuneStatus
            + ";mining_silk_touch=" + this.lastMiningSilkTouchStatus
            + ";mining_estimate=" + this.lastMiningResourceEstimateStatus
            + ";mining_danger=" + this.lastMiningDangerZoneStatus
            + ";mining_chunk=" + this.lastMiningChunkStatus
            + ";mining_progress=" + this.lastMiningProgressStatus
            + ";mining_smelt=" + this.lastMiningAutoSmeltStatus
            + ";mining_netherite=" + this.lastMiningNetheriteStatus
            + ";mining_diamond=" + this.lastMiningDiamondStatus
            + ";advanced_mining=" + joinStatusMap(this.advancedMiningStatuses)
            + ";advanced_gather=" + joinStatusMap(this.advancedGatherStatuses)
            + ";integrated=" + this.lastIntegratedReport
            + ";storage_decision=" + storageDecisionSummary()
            + ";storage_category=" + preferredChestCategoryForCarriedItems()
            + ";target=" + formatPos(this.currentTarget)
            + ";free_capacity=" + this.inventoryController.estimatedFreeCapacity()
            + ";chests=" + chestCategorySummary()
            + ";chest_items=" + chestTopItemSummary()
            + ";carry=" + this.inventoryController.summary()
            + ";stats=" + getGatherStats();
    }

    public String getGatherReport() {
        String target = this.currentTask == null ? "idle" : this.currentTask.resourceQuery();
        return "gather[target=" + target
            + ", paused=" + this.gatherPaused
            + ", pause_reason=" + (this.gatherPauseReason.isBlank() ? "-" : this.gatherPauseReason)
            + ", owner_support=" + (this.lastOwnerSupportTarget.isBlank() ? "-" : this.lastOwnerSupportTarget)
            + ", priority=" + this.lastPriorityStatus
            + ", system_health=" + this.lastSystemHealthStatus
            + ", system_event=" + this.lastIntegratedEvent
            + ", system_emotion=" + this.lastIntegratedEmotion
            + ", skill_library=" + this.lastSkillLibraryStatus
            + ", curriculum=" + this.lastCurriculumStatus
            + ", verification=" + this.lastVerificationStatus
            + ", codegen=" + this.lastCodegenStatus
            + ", crossdomain=" + this.lastCrossDomainStatus
            + ", adaptation=" + this.lastAdaptationStatus
            + ", mining_vein=" + this.lastMiningVeinStatus
            + ", mining_depth=" + this.lastMiningDepthStatus
            + ", mining_torch=" + this.lastMiningTorchStatus
            + ", mining_safety=" + this.lastMiningSafetyStatus
            + ", mining_tool=" + this.lastMiningToolStatus
            + ", mining_ore=" + this.lastMiningOreStatus
            + ", mining_strip=" + this.lastMiningStripMineStatus
            + ", mining_branch=" + this.lastMiningBranchStatus
            + ", mining_cave=" + this.lastMiningCaveStatus
            + ", mining_return=" + this.lastMiningReturnStatus
            + ", mining_inventory=" + this.lastMiningInventoryStatus
            + ", mining_lava=" + this.lastMiningLavaStatus
            + ", mining_gravel=" + this.lastMiningGravelStatus
            + ", mining_water=" + this.lastMiningWaterStatus
            + ", mining_xp=" + this.lastMiningXpStatus
            + ", mining_efficiency=" + this.lastMiningEfficiencyStatus
            + ", mining_fortune=" + this.lastMiningFortuneStatus
            + ", mining_silk_touch=" + this.lastMiningSilkTouchStatus
            + ", mining_estimate=" + this.lastMiningResourceEstimateStatus
            + ", mining_danger=" + this.lastMiningDangerZoneStatus
            + ", mining_chunk=" + this.lastMiningChunkStatus
            + ", mining_progress=" + this.lastMiningProgressStatus
            + ", mining_smelt=" + this.lastMiningAutoSmeltStatus
            + ", mining_netherite=" + this.lastMiningNetheriteStatus
            + ", mining_diamond=" + this.lastMiningDiamondStatus
            + ", advanced_mining=" + joinStatusMap(this.advancedMiningStatuses)
            + ", advanced_gather=" + joinStatusMap(this.advancedGatherStatuses)
            + ", integrated=" + this.lastIntegratedReport
            + ", storage_decision=" + storageDecisionSummary()
            + ", storage_category=" + preferredChestCategoryForCarriedItems()
            + ", current=" + formatPos(this.currentTarget)
            + ", free=" + this.inventoryController.estimatedFreeCapacity()
            + ", food_ready=" + this.inventoryController.hasFoodItems()
            + ", chest_categories=" + chestCategorySummary()
            + ", chest_items=" + chestTopItemSummary()
            + ", carry=" + this.inventoryController.summary()
            + ", stats=" + getGatherStats()
            + "]";
    }

    public String getDebugInfo() {
        int scanPreviewCount = this.currentTarget == null ? this.localFrontier.size() : 1;
        String chestSummary = this.chestMemories.values().stream()
            .sorted(Comparator.comparingLong(ChestMemory::lastSeenGameTime).reversed())
            .limit(MAX_CATEGORY_CHESTS)
            .map(memory -> memory.category() + "@" + formatPos(memory.position()) + "#free=" + memory.freeSlots())
            .reduce((left, right) -> left + "," + right)
            .orElse("none");
        return "gather_debug{"
            + "task=" + (this.currentTask == null ? "idle" : this.currentTask.resourceQuery())
            + ",paused=" + this.gatherPaused
            + ",pause_reason=" + (this.gatherPauseReason.isBlank() ? "-" : this.gatherPauseReason)
            + ",owner_support=" + (this.lastOwnerSupportTarget.isBlank() ? "-" : this.lastOwnerSupportTarget)
            + ",last_owner_support_tick=" + this.lastOwnerSupportTick
            + ",last_storage=" + storageDecisionSummary()
            + ",last_storage_tick=" + this.lastStorageTick
            + ",priority=" + this.lastPriorityStatus
            + ",system_health=" + this.lastSystemHealthStatus
            + ",system_event=" + this.lastIntegratedEvent
            + ",system_emotion=" + this.lastIntegratedEmotion
            + ",skill_library=" + this.lastSkillLibraryStatus
            + ",curriculum=" + this.lastCurriculumStatus
            + ",verification=" + this.lastVerificationStatus
            + ",codegen=" + this.lastCodegenStatus
            + ",crossdomain=" + this.lastCrossDomainStatus
            + ",adaptation=" + this.lastAdaptationStatus
            + ",mining_vein=" + this.lastMiningVeinStatus
            + ",mining_depth=" + this.lastMiningDepthStatus
            + ",mining_torch=" + this.lastMiningTorchStatus
            + ",mining_safety=" + this.lastMiningSafetyStatus
            + ",mining_tool=" + this.lastMiningToolStatus
            + ",mining_ore=" + this.lastMiningOreStatus
            + ",mining_strip=" + this.lastMiningStripMineStatus
            + ",mining_branch=" + this.lastMiningBranchStatus
            + ",mining_cave=" + this.lastMiningCaveStatus
            + ",mining_return=" + this.lastMiningReturnStatus
            + ",mining_inventory=" + this.lastMiningInventoryStatus
            + ",mining_lava=" + this.lastMiningLavaStatus
            + ",mining_gravel=" + this.lastMiningGravelStatus
            + ",mining_water=" + this.lastMiningWaterStatus
            + ",mining_xp=" + this.lastMiningXpStatus
            + ",mining_efficiency=" + this.lastMiningEfficiencyStatus
            + ",mining_fortune=" + this.lastMiningFortuneStatus
            + ",mining_silk_touch=" + this.lastMiningSilkTouchStatus
            + ",mining_estimate=" + this.lastMiningResourceEstimateStatus
            + ",mining_danger=" + this.lastMiningDangerZoneStatus
            + ",mining_chunk=" + this.lastMiningChunkStatus
            + ",mining_progress=" + this.lastMiningProgressStatus
            + ",mining_smelt=" + this.lastMiningAutoSmeltStatus
            + ",mining_netherite=" + this.lastMiningNetheriteStatus
            + ",mining_diamond=" + this.lastMiningDiamondStatus
            + ",advanced_mining=" + joinStatusMap(this.advancedMiningStatuses)
            + ",advanced_gather=" + joinStatusMap(this.advancedGatherStatuses)
            + ",cross_errors=" + this.crossSystemErrorCounts
            + ",target=" + formatPos(this.currentTarget)
            + ",last_pickup_tick=" + this.lastPickupTick
            + ",organize_pause=" + this.organizePauseTicks
            + ",give_retry=" + this.giveRetryCount
            + ",next_give_retry_tick=" + this.nextGiveRetryTick
            + ",free_capacity=" + this.inventoryController.estimatedFreeCapacity()
            + ",food_ready=" + this.inventoryController.hasFoodItems()
            + ",storage_category=" + preferredChestCategoryForCarriedItems()
            + ",carry_types=" + this.inventoryController.storedItemTypeCount()
            + ",scan_preview=" + scanPreviewCount
            + ",chests=" + chestSummary
            + ",chest_categories=" + chestCategorySummary()
            + ",chest_items=" + chestTopItemSummary()
            + "}";
    }

    public String selfTest() {
        GatherController probe = new GatherController(new InventoryController());
        probe.inventoryController.add(new ItemStack(Items.IRON_SWORD));
        probe.inventoryController.add(new ItemStack(Items.BREAD, 3));
        probe.inventoryController.add(new ItemStack(Items.COBBLESTONE, 64));
        boolean organized = probe.inventoryController.sortStoredItems();
        probe.recordGatheredStack(new ItemStack(Items.BREAD, 2));
        probe.recordGatheredStack(new ItemStack(Items.COBBLESTONE, 8));
        probe.pauseGather(null, "hostiles");
        probe.resumeGather(null);
        probe.giveRetryCount = 1;
        probe.nextGiveRetryTick = 80L;
        probe.lastOwnerSupportTick = 40L;
        probe.lastOwnerSupportTarget = "bread";
        probe.lastStorageDecision = StorageDecision.STORE_IN_NEARBY_CONTAINER;
        probe.lastStorageCategory = "food";
        probe.lastStorageReason = "category_chest_available";
        probe.lastStoragePos = new BlockPos(1, 64, 1);
        probe.lastStorageTick = 12L;
        probe.lastSkillLibraryStatus = "memory:skill_library:count=1";
        probe.lastCurriculumStatus = "memory:curriculum:focus=gather_food:queue=1";
        probe.lastVerificationStatus = "verification:pass";
        probe.lastCodegenStatus = "memory:codegen:count=1";
        probe.lastCrossDomainStatus = "gather:crossdomain:discovered=1";
        probe.lastAdaptationStatus = "gather:adaptation:inventory:food_priority";
        probe.lastMiningVeinStatus = "gather:mining:vein:connected=3:steps=2:pass=true";
        probe.lastMiningDepthStatus = "gather:mining:depth:resource=diamond:target_y=-59:nether=false";
        probe.lastMiningTorchStatus = "gather:mining:torch:interval=8:required=3:stock=8:shortage=0";
        probe.lastMiningSafetyStatus = "gather:mining:safety:level=medium:lava=false:gravel=true:water=false:hazards=2";
        probe.lastMiningToolStatus = "gather:mining:tool:item=iron_pickaxe:remaining=120:replace=false:reserve=1:query=diamond";
        probe.lastMiningOreStatus = "gather:mining:ore:matches=4:exposed=2:nearest=1,12,1:query=diamond";
        probe.lastMiningStripMineStatus = "gather:mining:strip:resource=diamond:spacing=2:lanes=2:heading=deeper";
        probe.lastMiningBranchStatus = "gather:mining:branch:resource=diamond:spacing=3:length=8:count=4:mode=target_lock";
        probe.lastMiningCaveStatus = "gather:mining:cave:mode=explore:biome=overworld:checkpoints=3:exposed=2";
        probe.lastMiningReturnStatus = "gather:mining:return:anchor=0,64,0:steps=18:urgent=false";
        probe.lastMiningInventoryStatus = "gather:mining:inventory:free=5:junk=96:rare=3:action=protect_rare";
        probe.lastMiningLavaStatus = "gather:mining:lava:detected=true:nether=false:action=bucket_cool";
        probe.lastMiningGravelStatus = "gather:mining:gravel:detected=true:shovel=true:support=true:action=support_then_clear";
        probe.lastMiningWaterStatus = "gather:mining:water:detected=true:bucket=true:blocks=true:action=bucket_source";
        probe.lastMiningXpStatus = "gather:mining:xp:orbs=4:bottles=1:owner_level=12:action=collect";
        probe.lastMiningEfficiencyStatus = "gather:mining:efficiency:score=82:grade=high:replace=false:inventory=false";
        probe.lastMiningFortuneStatus = "gather:mining:fortune:resource=diamond:prefer=true:yield=high";
        probe.lastMiningSilkTouchStatus = "gather:mining:silk_touch:resource=diamond:prefer=false:reason=direct_yield";
        probe.lastMiningResourceEstimateStatus = "gather:mining:estimate:resource=diamond:reserve=18:band=high";
        probe.lastMiningDangerZoneStatus = "gather:mining:danger:zones=4:level=high:cave=true";
        probe.lastMiningChunkStatus = "gather:mining:chunk:matches=7:chunks=9:query=diamond";
        probe.lastMiningProgressStatus = "gather:mining:progress:resource=diamond:percent=65:pace=locked:danger=high";
        probe.lastMiningAutoSmeltStatus = "gather:mining:smelt:resource=iron:raw=6:fuel=8:action=queue";
        probe.lastMiningNetheriteStatus = "gather:mining:netherite:active=false:target_y=15:mode=standby:danger=low";
        probe.lastMiningDiamondStatus = "gather:mining:diamond:active=true:target_y=-59:mode=extract:cave=true";
        probe.advancedMiningStatuses.put("mining_quarry", "gather:mining:quarry:active=true:benches=3:grade=high");
        probe.advancedGatherStatuses.put("gather_priority_engine", "gather:advanced:priority:focus=berry:danger=false:inventory=false");
        probe.chestMemories.put(
            new BlockPos(1, 64, 1).asLong(),
            new ChestMemory(new BlockPos(1, 64, 1), "food", List.of(new ChestStackMemory("bread", 4)), 18, 12L)
        );
        boolean junkCheck = !probe.isJunkItem(new ItemStack(Items.WHEAT_SEEDS, 8));
        NbtCompound root = new NbtCompound();
        probe.writeNbt(root);
        GatherController restored = new GatherController(new InventoryController());
        restored.readNbt(root);
        boolean statsRestored = restored.totalItemsCollected == probe.totalItemsCollected
            && restored.containerStoreCount == probe.containerStoreCount
            && restored.gatheredItemCounts.equals(probe.gatheredItemCounts)
            && restored.giveRetryCount == probe.giveRetryCount
            && restored.nextGiveRetryTick == probe.nextGiveRetryTick
            && restored.lastOwnerSupportTick == probe.lastOwnerSupportTick
            && restored.lastOwnerSupportTarget.equals(probe.lastOwnerSupportTarget)
            && restored.lastStorageDecision == probe.lastStorageDecision
            && restored.lastStorageCategory.equals(probe.lastStorageCategory)
            && restored.lastStorageReason.equals(probe.lastStorageReason)
            && formatPos(restored.lastStoragePos).equals(formatPos(probe.lastStoragePos))
            && restored.lastStorageTick == probe.lastStorageTick
            && restored.chestCategorySummary().equals(probe.chestCategorySummary())
            && restored.chestTopItemSummary().equals(probe.chestTopItemSummary())
            && restored.lastSkillLibraryStatus.equals(probe.lastSkillLibraryStatus)
            && restored.lastCurriculumStatus.equals(probe.lastCurriculumStatus)
            && restored.lastVerificationStatus.equals(probe.lastVerificationStatus)
            && restored.lastCodegenStatus.equals(probe.lastCodegenStatus)
            && restored.lastCrossDomainStatus.equals(probe.lastCrossDomainStatus)
            && restored.lastAdaptationStatus.equals(probe.lastAdaptationStatus)
            && restored.lastMiningVeinStatus.equals(probe.lastMiningVeinStatus)
            && restored.lastMiningDepthStatus.equals(probe.lastMiningDepthStatus)
            && restored.lastMiningTorchStatus.equals(probe.lastMiningTorchStatus)
            && restored.lastMiningSafetyStatus.equals(probe.lastMiningSafetyStatus)
            && restored.lastMiningToolStatus.equals(probe.lastMiningToolStatus)
            && restored.lastMiningOreStatus.equals(probe.lastMiningOreStatus)
            && restored.lastMiningStripMineStatus.equals(probe.lastMiningStripMineStatus)
            && restored.lastMiningBranchStatus.equals(probe.lastMiningBranchStatus)
            && restored.lastMiningCaveStatus.equals(probe.lastMiningCaveStatus)
            && restored.lastMiningReturnStatus.equals(probe.lastMiningReturnStatus)
            && restored.lastMiningInventoryStatus.equals(probe.lastMiningInventoryStatus)
            && restored.lastMiningLavaStatus.equals(probe.lastMiningLavaStatus)
            && restored.lastMiningGravelStatus.equals(probe.lastMiningGravelStatus)
            && restored.lastMiningWaterStatus.equals(probe.lastMiningWaterStatus)
            && restored.lastMiningXpStatus.equals(probe.lastMiningXpStatus)
            && restored.lastMiningEfficiencyStatus.equals(probe.lastMiningEfficiencyStatus)
            && restored.lastMiningFortuneStatus.equals(probe.lastMiningFortuneStatus)
            && restored.lastMiningSilkTouchStatus.equals(probe.lastMiningSilkTouchStatus)
            && restored.lastMiningResourceEstimateStatus.equals(probe.lastMiningResourceEstimateStatus)
            && restored.lastMiningDangerZoneStatus.equals(probe.lastMiningDangerZoneStatus)
            && restored.lastMiningChunkStatus.equals(probe.lastMiningChunkStatus)
            && restored.lastMiningProgressStatus.equals(probe.lastMiningProgressStatus)
            && restored.lastMiningAutoSmeltStatus.equals(probe.lastMiningAutoSmeltStatus)
            && restored.lastMiningNetheriteStatus.equals(probe.lastMiningNetheriteStatus)
            && restored.lastMiningDiamondStatus.equals(probe.lastMiningDiamondStatus)
            && restored.advancedMiningStatuses.equals(probe.advancedMiningStatuses)
            && restored.advancedGatherStatuses.equals(probe.advancedGatherStatuses);
        boolean foodReady = probe.inventoryController.hasFoodItems();
        return "gather:self_test:"
            + (organized ? "organized" : "stable")
            + ":junk=" + (junkCheck ? "ok" : "fail")
            + ":food=" + (foodReady ? "ok" : "missing")
            + ":stats=" + (statsRestored ? "ok" : "mismatch")
            + ":v6=" + (!probe.lastSkillLibraryStatus.isBlank() && !probe.lastCurriculumStatus.isBlank() && !probe.lastCodegenStatus.isBlank())
            + ":advanced_mining=" + !probe.advancedMiningStatuses.isEmpty()
            + ":advanced_gather=" + !probe.advancedGatherStatuses.isEmpty()
            + ":storage=" + probe.preferredChestCategoryForCarriedItems()
            + ":report=" + restored.getGatherReport();
    }

    private void recordGatheredStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        String itemId = Registries.ITEM.getId(stack.getItem()).getPath();
        this.totalItemsCollected += stack.getCount();
        this.gatheredItemCounts.merge(itemId, stack.getCount(), Integer::sum);
    }

    private boolean isJunkItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        String itemId = Registries.ITEM.getId(stack.getItem()).getPath();
        int carriedCount = this.inventoryController.countExactTarget(itemId);
        return this.inventoryController.shouldDiscard(stack.getItem(), carriedCount)
            || (itemId.contains("seed") && carriedCount >= JUNK_ITEM_THRESHOLD);
    }

    private String formatPos(BlockPos pos) {
        if (pos == null) {
            return "-";
        }
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private void reportOwner(CompanionEntity companion, String key, String fallback) {
        reportOwner(companion, key, fallback, Map.of());
    }

    private void reportOwner(CompanionEntity companion, String key, String fallback, Map<String, String> replacements) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        long gameTime = companion.getWorld().getTime();
        if (this.lastSpokenGatherTick != Long.MIN_VALUE && gameTime - this.lastSpokenGatherTick < GATHER_REPORT_COOLDOWN_TICKS) {
            return;
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null || !companion.getDialogueThrottle().trySpeak(gameTime, companion.getTarget() != null)) {
            return;
        }
        String resolved = ResponseTemplateLoader.get(key, fallback);
        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            resolved = resolved.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        owner.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> " + resolved), false);
        this.lastSpokenGatherTick = gameTime;
    }

    private boolean hasDirectBlockInteraction(CompanionEntity companion, BlockPos pos) {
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

    private boolean navigateToCachedOrDirect(CompanionEntity companion, BlockPos target, double speed, String routeLabel) {
        if (companion == null || target == null) {
            return false;
        }
        BlockPos navigationTarget = companion.getMemorySystem()
            .getCachedRoute(companion.getBlockPos(), target, currentDimensionId(companion), companion.getWorld().isNight())
            .map(route -> nextWaypointForCurrentPosition(route, companion.getBlockPos(), target))
            .orElse(target);
        boolean started = companion.getNavigation().startMovingTo(
            navigationTarget.getX() + 0.5D,
            navigationTarget.getY(),
            navigationTarget.getZ() + 0.5D,
            speed
        );
        if (started) {
            cacheActiveNavigation(companion, target, routeLabel);
        }
        return started;
    }

    private void cacheActiveNavigation(CompanionEntity companion, BlockPos target, String routeLabel) {
        if (companion == null || target == null) {
            return;
        }
        List<BlockPos> waypoints = extractNavigationWaypoints(companion.getNavigation().getCurrentPath(), target);
        companion.getMemorySystem().cacheRoute(
            companion.getBlockPos(),
            target,
            waypoints,
            currentDimensionId(companion),
            routeLabel,
            0.0D,
            companion.getMemorySystem().getDangerLevel(target) > 0.5D,
            companion.getWorld().isNight()
        );
    }

    private List<BlockPos> extractNavigationWaypoints(Path path, BlockPos target) {
        List<BlockPos> waypoints = new ArrayList<>();
        if (path != null) {
            for (int index = 0; index < path.getLength(); index++) {
                PathNode node = path.getNode(index);
                waypoints.add(new BlockPos(node.x, node.y, node.z));
            }
        }
        if (waypoints.isEmpty()) {
            waypoints.add(target.toImmutable());
        }
        if (!waypoints.getLast().equals(target)) {
            waypoints.add(target.toImmutable());
        }
        return List.copyOf(waypoints);
    }

    private BlockPos nextWaypointForCurrentPosition(MemorySystem.CachedRoute route, BlockPos current, BlockPos fallback) {
        if (route == null || route.waypoints().isEmpty() || current == null) {
            return fallback;
        }
        for (BlockPos waypoint : route.waypoints()) {
            if (!waypoint.isWithinDistance(current, 2.0D)) {
                return waypoint;
            }
        }
        return fallback;
    }

    private String currentDimensionId(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return "unknown";
        }
        return companion.getWorld().getRegistryKey().getValue().getPath();
    }

    private static String sanitizeReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return "player_command";
        }
        String normalized = reason.toLowerCase(Locale.ROOT);
        StringBuilder builder = new StringBuilder();
        for (int index = 0; index < normalized.length(); index++) {
            char character = normalized.charAt(index);
            if ((character >= 'a' && character <= 'z') || (character >= '0' && character <= '9') || character == '_' || character == '-') {
                builder.append(character);
            } else {
                builder.append('_');
            }
        }
        return builder.toString();
    }

    private StorageDecision storageDecisionFromName(String value) {
        if (value == null || value.isBlank()) {
            return StorageDecision.KEEP;
        }
        for (StorageDecision decision : StorageDecision.values()) {
            if (decision.name().equals(value)) {
                return decision;
            }
        }
        return StorageDecision.KEEP;
    }

    static int resolveRequestedAmount(int requestedAmount) {
        return requestedAmount > 0 ? requestedAmount : 1;
    }

    static boolean shouldCompleteGather(int matchingCount, int requestedAmount) {
        return matchingCount >= resolveRequestedAmount(requestedAmount);
    }

    static String gatherOutcomeKind(boolean success, String summary) {
        if (success) {
            return "resource_collected";
        }
        String normalizedSummary = summary == null ? "" : summary.toLowerCase(Locale.ROOT);
        if (normalizedSummary.contains("storage was full of rarer items")) {
            return "inventory_full_preserving_budget";
        }
        if (normalizedSummary.contains("no matching gather target remained nearby")) {
            return "target_not_found";
        }
        return "gather_failed";
    }

    private record BlockedGatherCandidate(BlockPos position, long blockedAtTick, BlockPos blockedFrom) {
    }

    private enum VerticalRetryFailureCause {
        NONE(0),
        BODY_AWKWARD(1),
        PATH_OBSTRUCTED(2);

        private final int code;

        VerticalRetryFailureCause(int code) {
            this.code = code;
        }

        int code() {
            return this.code;
        }

        static VerticalRetryFailureCause fromCode(int code) {
            for (VerticalRetryFailureCause cause : values()) {
                if (cause.code == code) {
                    return cause;
                }
            }
            return NONE;
        }
    }

    private enum VerticalRetryEdgeSide {
        NONE(0),
        HIGH_SIDE(1),
        LOW_SIDE(2);

        private final int code;

        VerticalRetryEdgeSide(int code) {
            this.code = code;
        }

        int code() {
            return this.code;
        }

        static VerticalRetryEdgeSide fromCode(int code) {
            for (VerticalRetryEdgeSide side : values()) {
                if (side.code == code) {
                    return side;
                }
            }
            return NONE;
        }
    }

    private enum VerticalRetryStyle {
        NONE(0),
        UPWARD(1),
        DOWNWARD(2);

        private final int code;

        VerticalRetryStyle(int code) {
            this.code = code;
        }

        int code() {
            return this.code;
        }

        static VerticalRetryStyle fromCode(int code) {
            for (VerticalRetryStyle style : values()) {
                if (style.code == code) {
                    return style;
                }
            }
            return NONE;
        }
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtCompound gatherNbt = new NbtCompound();
        gatherNbt.putLong("LastPickupTick", this.lastPickupTick);
        gatherNbt.putLong("LastOrganizeTick", this.lastOrganizeTick);
        gatherNbt.putInt("HarvestCooldown", this.harvestCooldown);
        gatherNbt.putInt("MissedSearchTicks", this.missedSearchTicks);
        gatherNbt.putInt("OrganizePauseTicks", this.organizePauseTicks);
        gatherNbt.putInt("TotalItemsCollected", this.totalItemsCollected);
        gatherNbt.putInt("ContainerStoreCount", this.containerStoreCount);
        gatherNbt.putInt("ContainerRetrieveCount", this.containerRetrieveCount);
        gatherNbt.putLong("NextGiveRetryTick", this.nextGiveRetryTick);
        gatherNbt.putInt("GiveRetryCount", this.giveRetryCount);
        gatherNbt.putLong("LastOwnerSupportTick", this.lastOwnerSupportTick);
        gatherNbt.putString("LastOwnerSupportTarget", this.lastOwnerSupportTarget);
        gatherNbt.putString("LastStorageDecision", this.lastStorageDecision.name());
        gatherNbt.putString("LastStorageCategory", this.lastStorageCategory);
        gatherNbt.putString("LastStorageReason", this.lastStorageReason);
        gatherNbt.putLong("LastStorageTick", this.lastStorageTick);
        if (this.lastStoragePos != null) {
            gatherNbt.putIntArray("LastStoragePos", new int[] {this.lastStoragePos.getX(), this.lastStoragePos.getY(), this.lastStoragePos.getZ()});
        }
        gatherNbt.putBoolean("GatherPaused", this.gatherPaused);
        gatherNbt.putString("GatherPauseReason", this.gatherPauseReason);
        if (this.currentTarget != null) {
            gatherNbt.putIntArray("CurrentTarget", new int[] {this.currentTarget.getX(), this.currentTarget.getY(), this.currentTarget.getZ()});
        }
        NbtList gatheredList = new NbtList();
        for (Map.Entry<String, Integer> entry : this.gatheredItemCounts.entrySet()) {
            NbtCompound itemNbt = new NbtCompound();
            itemNbt.putString("ItemId", entry.getKey());
            itemNbt.putInt("Count", entry.getValue());
            gatheredList.add(itemNbt);
        }
        gatherNbt.put("GatheredItems", gatheredList);
        NbtList chestList = new NbtList();
        for (ChestMemory memory : this.chestMemories.values()) {
            chestList.add(memory.toNbt());
        }
        gatherNbt.put("ChestMemories", chestList);
        gatherNbt.putLong("LastIntegrationTick", this.lastIntegrationTick);
        gatherNbt.putLong("LastDashboardTick", this.lastDashboardTick);
        gatherNbt.putLong("LastEventTick", this.lastEventTick);
        gatherNbt.putLong("LastHealthTick", this.lastHealthTick);
        gatherNbt.putString("LastIntegratedReport", this.lastIntegratedReport);
        gatherNbt.putString("LastIntegratedEvent", this.lastIntegratedEvent);
        gatherNbt.putString("LastIntegratedEmotion", this.lastIntegratedEmotion);
        gatherNbt.putString("LastSystemHealthStatus", this.lastSystemHealthStatus);
        gatherNbt.putString("LastPriorityStatus", this.lastPriorityStatus);
        gatherNbt.putString("LastSkillLibraryStatus", this.lastSkillLibraryStatus);
        gatherNbt.putString("LastCurriculumStatus", this.lastCurriculumStatus);
        gatherNbt.putString("LastVerificationStatus", this.lastVerificationStatus);
        gatherNbt.putString("LastCodegenStatus", this.lastCodegenStatus);
        gatherNbt.putString("LastCrossDomainStatus", this.lastCrossDomainStatus);
        gatherNbt.putString("LastAdaptationStatus", this.lastAdaptationStatus);
        gatherNbt.putString("LastMiningVeinStatus", this.lastMiningVeinStatus);
        gatherNbt.putString("LastMiningDepthStatus", this.lastMiningDepthStatus);
        gatherNbt.putString("LastMiningTorchStatus", this.lastMiningTorchStatus);
        gatherNbt.putString("LastMiningSafetyStatus", this.lastMiningSafetyStatus);
        gatherNbt.putString("LastMiningToolStatus", this.lastMiningToolStatus);
        gatherNbt.putString("LastMiningOreStatus", this.lastMiningOreStatus);
        gatherNbt.putString("LastMiningStripMineStatus", this.lastMiningStripMineStatus);
        gatherNbt.putString("LastMiningBranchStatus", this.lastMiningBranchStatus);
        gatherNbt.putString("LastMiningCaveStatus", this.lastMiningCaveStatus);
        gatherNbt.putString("LastMiningReturnStatus", this.lastMiningReturnStatus);
        gatherNbt.putString("LastMiningInventoryStatus", this.lastMiningInventoryStatus);
        gatherNbt.putString("LastMiningLavaStatus", this.lastMiningLavaStatus);
        gatherNbt.putString("LastMiningGravelStatus", this.lastMiningGravelStatus);
        gatherNbt.putString("LastMiningWaterStatus", this.lastMiningWaterStatus);
        gatherNbt.putString("LastMiningXpStatus", this.lastMiningXpStatus);
        gatherNbt.putString("LastMiningEfficiencyStatus", this.lastMiningEfficiencyStatus);
        gatherNbt.putString("LastMiningFortuneStatus", this.lastMiningFortuneStatus);
        gatherNbt.putString("LastMiningSilkTouchStatus", this.lastMiningSilkTouchStatus);
        gatherNbt.putString("LastMiningResourceEstimateStatus", this.lastMiningResourceEstimateStatus);
        gatherNbt.putString("LastMiningDangerZoneStatus", this.lastMiningDangerZoneStatus);
        gatherNbt.putString("LastMiningChunkStatus", this.lastMiningChunkStatus);
        gatherNbt.putString("LastMiningProgressStatus", this.lastMiningProgressStatus);
        gatherNbt.putString("LastMiningAutoSmeltStatus", this.lastMiningAutoSmeltStatus);
        gatherNbt.putString("LastMiningNetheriteStatus", this.lastMiningNetheriteStatus);
        gatherNbt.putString("LastMiningDiamondStatus", this.lastMiningDiamondStatus);
        gatherNbt.put("AdvancedMiningStatuses", toStatusNbt(this.advancedMiningStatuses));
        gatherNbt.put("AdvancedGatherStatuses", toStatusNbt(this.advancedGatherStatuses));
        NbtCompound crossSystemErrors = new NbtCompound();
        for (Map.Entry<String, Integer> entry : this.crossSystemErrorCounts.entrySet()) {
            crossSystemErrors.putInt(entry.getKey(), Math.max(0, entry.getValue()));
        }
        gatherNbt.put("CrossSystemErrors", crossSystemErrors);
        NbtCompound gatherSystemsNbt = new NbtCompound();
        if (this.farmingTaskController != null) {
            this.farmingTaskController.writeFarmNbt(gatherSystemsNbt);
        }
        if (this.animalTaskController != null) {
            this.animalTaskController.writeAnimalNbt(gatherSystemsNbt);
        }
        if (this.tradeTaskController != null) {
            this.tradeTaskController.writeTradeNbt(gatherSystemsNbt);
        }
        if (this.utilityTaskController != null) {
            this.utilityTaskController.writeUtilityNbt(gatherSystemsNbt);
            this.utilityTaskController.writeSurvivalNbt(gatherSystemsNbt);
        }
        gatherNbt.put(NBT_KEY_GATHER_SYSTEMS, gatherSystemsNbt);
        NbtCompound learningNbt = new NbtCompound();
        this.gatherLearningOrchestrator.writeNbt(learningNbt);
        gatherNbt.put("GatherLearningOrchestrator", learningNbt);
        nbt.put("GatherRuntime", gatherNbt);
    }

    public void readNbt(NbtCompound nbt) {
        this.lastPickupTick = Long.MIN_VALUE;
        this.lastOrganizeTick = Long.MIN_VALUE;
        this.harvestCooldown = 0;
        this.missedSearchTicks = 0;
        this.organizePauseTicks = 0;
        this.currentTarget = null;
        this.totalItemsCollected = 0;
        this.containerStoreCount = 0;
        this.containerRetrieveCount = 0;
        this.nextGiveRetryTick = 0L;
        this.giveRetryCount = 0;
        this.lastOwnerSupportTick = Long.MIN_VALUE;
        this.lastOwnerSupportTarget = "";
        this.lastStorageDecision = StorageDecision.KEEP;
        this.lastStorageCategory = "";
        this.lastStorageReason = "";
        this.lastStoragePos = null;
        this.lastStorageTick = Long.MIN_VALUE;
        this.gatherPaused = false;
        this.gatherPauseReason = "";
        this.gatheredItemCounts.clear();
        this.chestMemories.clear();
        this.lastIntegrationTick = Long.MIN_VALUE;
        this.lastDashboardTick = Long.MIN_VALUE;
        this.lastEventTick = Long.MIN_VALUE;
        this.lastHealthTick = Long.MIN_VALUE;
        this.lastIntegratedReport = "";
        this.lastIntegratedEvent = "";
        this.lastIntegratedEmotion = "gather:emotion=calm";
        this.lastSystemHealthStatus = "gather:systems:health=stable";
        this.lastPriorityStatus = "gather:priority:focus=gather";
        this.lastSkillLibraryStatus = "memory:skill_library:count=0";
        this.lastCurriculumStatus = "memory:curriculum:focus=bootstrap_gather:queue=1";
        this.lastVerificationStatus = "verification:idle";
        this.lastCodegenStatus = "memory:codegen:count=0";
        this.lastCrossDomainStatus = "gather:crossdomain:idle";
        this.lastAdaptationStatus = "gather:adaptation:idle";
        this.lastMiningVeinStatus = "gather:mining:vein:connected=0:steps=0:pass=false";
        this.lastMiningDepthStatus = "gather:mining:depth:resource=coal:target_y=96:nether=false";
        this.lastMiningTorchStatus = "gather:mining:torch:interval=10:required=0:stock=0:shortage=0";
        this.lastMiningSafetyStatus = "gather:mining:safety:level=low:lava=false:gravel=false:water=false:hazards=0";
        this.lastMiningToolStatus = "gather:mining:tool:item=none:remaining=0:replace=true:reserve=0";
        this.lastMiningOreStatus = "gather:mining:ore:matches=0:exposed=0:nearest=-:query=none";
        this.lastMiningStripMineStatus = "gather:mining:strip:resource=coal:spacing=3:lanes=1:heading=steady";
        this.lastMiningBranchStatus = "gather:mining:branch:resource=coal:spacing=4:length=4:count=1:mode=survey";
        this.lastMiningCaveStatus = "gather:mining:cave:mode=tunnel:biome=overworld:checkpoints=1:exposed=0";
        this.lastMiningReturnStatus = "gather:mining:return:anchor=-:steps=0:urgent=false";
        this.lastMiningInventoryStatus = "gather:mining:inventory:free=0:junk=0:rare=0:action=keep_mining";
        this.lastMiningLavaStatus = "gather:mining:lava:detected=false:nether=false:action=clear";
        this.lastMiningGravelStatus = "gather:mining:gravel:detected=false:shovel=false:support=false:action=clear";
        this.lastMiningWaterStatus = "gather:mining:water:detected=false:bucket=false:blocks=false:action=clear";
        this.lastMiningXpStatus = "gather:mining:xp:orbs=0:bottles=0:owner_level=0:action=idle";
        this.lastMiningEfficiencyStatus = "gather:mining:efficiency:score=0:grade=low:replace=false:inventory=false";
        this.lastMiningFortuneStatus = "gather:mining:fortune:resource=coal:prefer=false:yield=low";
        this.lastMiningSilkTouchStatus = "gather:mining:silk_touch:resource=coal:prefer=false:reason=direct_yield";
        this.lastMiningResourceEstimateStatus = "gather:mining:estimate:resource=coal:reserve=0:band=low";
        this.lastMiningDangerZoneStatus = "gather:mining:danger:zones=0:level=low:cave=false";
        this.lastMiningChunkStatus = "gather:mining:chunk:matches=0:chunks=0:query=none";
        this.lastMiningProgressStatus = "gather:mining:progress:resource=coal:percent=0:pace=approaching:danger=low";
        this.lastMiningAutoSmeltStatus = "gather:mining:smelt:resource=coal:raw=0:fuel=0:action=skip";
        this.lastMiningNetheriteStatus = "gather:mining:netherite:active=false:target_y=15:mode=standby:danger=low";
        this.lastMiningDiamondStatus = "gather:mining:diamond:active=false:target_y=-59:mode=standby:cave=false";
        this.advancedMiningStatuses.clear();
        this.advancedGatherStatuses.clear();
        this.crossSystemErrorCounts.clear();
        this.cachedResourceDashboard = Map.of();
        if (nbt == null || !nbt.contains("GatherRuntime")) {
            return;
        }
        NbtCompound gatherNbt = nbt.getCompound("GatherRuntime");
        this.lastPickupTick = gatherNbt.getLong("LastPickupTick");
        this.lastOrganizeTick = gatherNbt.getLong("LastOrganizeTick");
        this.harvestCooldown = gatherNbt.getInt("HarvestCooldown");
        this.missedSearchTicks = gatherNbt.getInt("MissedSearchTicks");
        this.organizePauseTicks = gatherNbt.getInt("OrganizePauseTicks");
        this.totalItemsCollected = gatherNbt.getInt("TotalItemsCollected");
        this.containerStoreCount = gatherNbt.getInt("ContainerStoreCount");
        this.containerRetrieveCount = gatherNbt.getInt("ContainerRetrieveCount");
        this.nextGiveRetryTick = gatherNbt.getLong("NextGiveRetryTick");
        this.giveRetryCount = gatherNbt.getInt("GiveRetryCount");
        this.lastOwnerSupportTick = gatherNbt.getLong("LastOwnerSupportTick");
        this.lastOwnerSupportTarget = gatherNbt.getString("LastOwnerSupportTarget");
        this.lastStorageDecision = storageDecisionFromName(gatherNbt.getString("LastStorageDecision"));
        this.lastStorageCategory = gatherNbt.getString("LastStorageCategory");
        this.lastStorageReason = gatherNbt.getString("LastStorageReason");
        this.lastStorageTick = gatherNbt.getLong("LastStorageTick");
        if (gatherNbt.contains("LastStoragePos")) {
            int[] pos = gatherNbt.getIntArray("LastStoragePos");
            if (pos.length == 3) {
                this.lastStoragePos = new BlockPos(pos[0], pos[1], pos[2]);
            }
        }
        this.gatherPaused = gatherNbt.getBoolean("GatherPaused");
        this.gatherPauseReason = gatherNbt.getString("GatherPauseReason");
        if (gatherNbt.contains("CurrentTarget")) {
            int[] pos = gatherNbt.getIntArray("CurrentTarget");
            if (pos.length == 3) {
                this.currentTarget = new BlockPos(pos[0], pos[1], pos[2]);
            }
        }
        NbtList gatheredList = gatherNbt.getList("GatheredItems", NbtElement.COMPOUND_TYPE);
        for (NbtElement element : gatheredList) {
            NbtCompound itemNbt = (NbtCompound) element;
            this.gatheredItemCounts.put(itemNbt.getString("ItemId"), itemNbt.getInt("Count"));
        }
        NbtList chestList = gatherNbt.getList("ChestMemories", NbtElement.COMPOUND_TYPE);
        for (NbtElement element : chestList) {
            ChestMemory memory = ChestMemory.fromNbt((NbtCompound) element);
            this.chestMemories.put(memory.position().asLong(), memory);
        }
        this.lastIntegrationTick = gatherNbt.getLong("LastIntegrationTick");
        this.lastDashboardTick = gatherNbt.getLong("LastDashboardTick");
        this.lastEventTick = gatherNbt.getLong("LastEventTick");
        this.lastHealthTick = gatherNbt.getLong("LastHealthTick");
        this.lastIntegratedReport = gatherNbt.getString("LastIntegratedReport");
        this.lastIntegratedEvent = gatherNbt.getString("LastIntegratedEvent");
        this.lastIntegratedEmotion = gatherNbt.getString("LastIntegratedEmotion");
        this.lastSystemHealthStatus = gatherNbt.getString("LastSystemHealthStatus");
        this.lastPriorityStatus = gatherNbt.getString("LastPriorityStatus");
        this.lastSkillLibraryStatus = gatherNbt.getString("LastSkillLibraryStatus");
        this.lastCurriculumStatus = gatherNbt.getString("LastCurriculumStatus");
        this.lastVerificationStatus = gatherNbt.getString("LastVerificationStatus");
        this.lastCodegenStatus = gatherNbt.getString("LastCodegenStatus");
        this.lastCrossDomainStatus = gatherNbt.getString("LastCrossDomainStatus");
        this.lastAdaptationStatus = gatherNbt.getString("LastAdaptationStatus");
        this.lastMiningVeinStatus = gatherNbt.getString("LastMiningVeinStatus");
        this.lastMiningDepthStatus = gatherNbt.getString("LastMiningDepthStatus");
        this.lastMiningTorchStatus = gatherNbt.getString("LastMiningTorchStatus");
        this.lastMiningSafetyStatus = gatherNbt.getString("LastMiningSafetyStatus");
        this.lastMiningToolStatus = firstNonBlank(gatherNbt.getString("LastMiningToolStatus"), this.lastMiningToolStatus);
        this.lastMiningOreStatus = firstNonBlank(gatherNbt.getString("LastMiningOreStatus"), this.lastMiningOreStatus);
        this.lastMiningStripMineStatus = firstNonBlank(gatherNbt.getString("LastMiningStripMineStatus"), this.lastMiningStripMineStatus);
        this.lastMiningBranchStatus = firstNonBlank(gatherNbt.getString("LastMiningBranchStatus"), this.lastMiningBranchStatus);
        this.lastMiningCaveStatus = firstNonBlank(gatherNbt.getString("LastMiningCaveStatus"), this.lastMiningCaveStatus);
        this.lastMiningReturnStatus = firstNonBlank(gatherNbt.getString("LastMiningReturnStatus"), this.lastMiningReturnStatus);
        this.lastMiningInventoryStatus = firstNonBlank(gatherNbt.getString("LastMiningInventoryStatus"), this.lastMiningInventoryStatus);
        this.lastMiningLavaStatus = firstNonBlank(gatherNbt.getString("LastMiningLavaStatus"), this.lastMiningLavaStatus);
        this.lastMiningGravelStatus = firstNonBlank(gatherNbt.getString("LastMiningGravelStatus"), this.lastMiningGravelStatus);
        this.lastMiningWaterStatus = firstNonBlank(gatherNbt.getString("LastMiningWaterStatus"), this.lastMiningWaterStatus);
        this.lastMiningXpStatus = firstNonBlank(gatherNbt.getString("LastMiningXpStatus"), this.lastMiningXpStatus);
        this.lastMiningEfficiencyStatus = firstNonBlank(gatherNbt.getString("LastMiningEfficiencyStatus"), this.lastMiningEfficiencyStatus);
        this.lastMiningFortuneStatus = firstNonBlank(gatherNbt.getString("LastMiningFortuneStatus"), this.lastMiningFortuneStatus);
        this.lastMiningSilkTouchStatus = firstNonBlank(gatherNbt.getString("LastMiningSilkTouchStatus"), this.lastMiningSilkTouchStatus);
        this.lastMiningResourceEstimateStatus = firstNonBlank(gatherNbt.getString("LastMiningResourceEstimateStatus"), this.lastMiningResourceEstimateStatus);
        this.lastMiningDangerZoneStatus = firstNonBlank(gatherNbt.getString("LastMiningDangerZoneStatus"), this.lastMiningDangerZoneStatus);
        this.lastMiningChunkStatus = firstNonBlank(gatherNbt.getString("LastMiningChunkStatus"), this.lastMiningChunkStatus);
        this.lastMiningProgressStatus = firstNonBlank(gatherNbt.getString("LastMiningProgressStatus"), this.lastMiningProgressStatus);
        this.lastMiningAutoSmeltStatus = firstNonBlank(gatherNbt.getString("LastMiningAutoSmeltStatus"), this.lastMiningAutoSmeltStatus);
        this.lastMiningNetheriteStatus = firstNonBlank(gatherNbt.getString("LastMiningNetheriteStatus"), this.lastMiningNetheriteStatus);
        this.lastMiningDiamondStatus = firstNonBlank(gatherNbt.getString("LastMiningDiamondStatus"), this.lastMiningDiamondStatus);
        readStatusNbt(gatherNbt.getCompound("AdvancedMiningStatuses"), this.advancedMiningStatuses);
        readStatusNbt(gatherNbt.getCompound("AdvancedGatherStatuses"), this.advancedGatherStatuses);
        NbtCompound crossSystemErrors = gatherNbt.getCompound("CrossSystemErrors");
        for (String key : crossSystemErrors.getKeys()) {
            this.crossSystemErrorCounts.put(key, Math.max(0, crossSystemErrors.getInt(key)));
        }
        NbtCompound gatherSystemsNbt = gatherNbt.getCompound(NBT_KEY_GATHER_SYSTEMS);
        if (this.farmingTaskController != null) {
            this.farmingTaskController.readFarmNbt(gatherSystemsNbt);
        }
        if (this.animalTaskController != null) {
            this.animalTaskController.readAnimalNbt(gatherSystemsNbt);
        }
        if (this.tradeTaskController != null) {
            this.tradeTaskController.readTradeNbt(gatherSystemsNbt);
        }
        if (this.utilityTaskController != null) {
            this.utilityTaskController.readUtilityNbt(gatherSystemsNbt);
            this.utilityTaskController.readSurvivalNbt(gatherSystemsNbt);
        }
        if (gatherNbt.contains("GatherLearningOrchestrator")) {
            this.gatherLearningOrchestrator.readNbt(gatherNbt.getCompound("GatherLearningOrchestrator"), null);
        }
    }

    private record ChestMemory(BlockPos position, String category, List<ChestStackMemory> items, int freeSlots, long lastSeenGameTime) {
        NbtCompound toNbt() {
            NbtCompound nbt = new NbtCompound();
            nbt.putLong("Pos", this.position.asLong());
            nbt.putString("Category", this.category);
            nbt.putInt("FreeSlots", this.freeSlots);
            nbt.putLong("LastSeenGameTime", this.lastSeenGameTime);
            NbtList list = new NbtList();
            for (ChestStackMemory item : this.items) {
                list.add(item.toNbt());
            }
            nbt.put("Items", list);
            return nbt;
        }

        static ChestMemory fromNbt(NbtCompound nbt) {
            List<ChestStackMemory> items = new ArrayList<>();
            NbtList list = nbt.getList("Items", NbtElement.COMPOUND_TYPE);
            for (NbtElement element : list) {
                items.add(ChestStackMemory.fromNbt((NbtCompound) element));
            }
            return new ChestMemory(
                BlockPos.fromLong(nbt.getLong("Pos")),
                nbt.getString("Category"),
                List.copyOf(items),
                nbt.getInt("FreeSlots"),
                nbt.getLong("LastSeenGameTime")
            );
        }
    }

    private record ChestStackMemory(String itemId, int count) {
        NbtCompound toNbt() {
            NbtCompound nbt = new NbtCompound();
            nbt.putString("ItemId", this.itemId);
            nbt.putInt("Count", this.count);
            return nbt;
        }

        static ChestStackMemory fromNbt(NbtCompound nbt) {
            return new ChestStackMemory(nbt.getString("ItemId"), nbt.getInt("Count"));
        }
    }

}
