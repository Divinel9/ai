package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.behavior.AutonomyLevel;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import com.google.gson.JsonObject;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Queue;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class GatherController {
    private static final long SEARCH_IDLE_STALL_TICKS = 40L;
    private static final long SEARCH_ACTIVE_STALL_TICKS = 100L;
    private static final double SEARCH_ANCHOR_ARRIVAL_DISTANCE_SQ = 6.25D;
    private static final int GATHER_EXPLORE_HANDOFF_MISSED_TICKS = 20;

    private static final int LOCAL_GATHER_FRONTIER_LIMIT = 10;
    private static final long LOCAL_BLOCKED_CANDIDATE_COOLDOWN_TICKS = 80L;
    private static final double LOCAL_BLOCKED_REQUEUE_DISTANCE_SQ = 4.0D;
    private static final double LOCAL_REPOSITION_RANGE = 4.5D;
    private static final double LOCAL_REPOSITION_OFFSET = 1.4D;
    private static final long LOCAL_REPOSITION_COOLDOWN_TICKS = 10L;
    private static final long LOCAL_REPOSITION_STALL_TICKS = 20L;
    private static final long LOCAL_VERTICAL_RETRY_STYLE_COOLDOWN_TICKS = 40L;

    private final InventoryController inventoryController;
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

    public GatherController(InventoryController inventoryController) {
        this.inventoryController = inventoryController;
    }

    public void tick(CompanionEntity companion) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null || companion.isInFirstContactSequence() || companion.getTarget() != null) {
            return;
        }

        if (this.harvestCooldown > 0) {
            this.harvestCooldown--;
        }

        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.GATHER_RESOURCE
            || companion.getBehaviorSettings().getRequestedResource().isBlank()) {
            this.currentTask = null;
            this.currentTarget = null;
            this.currentTargetFromLocalFrontier = false;
            clearSearchState();
            this.missedSearchTicks = 0;
            runBackgroundStorage(companion, owner);
            tryPickupNearbyDrops(companion, "", 0);
            return;
        }

        String query = normalizeResourceQuery(companion.getBehaviorSettings().getRequestedResource());
        int requestedAmount = resolveRequestedAmount(companion.getBehaviorSettings().getRequestedResourceAmount());
        this.currentTask = new GatherTask(query, 10);
        if (syncVerifiedGatherCarryState(query)) {
            refreshQueuedPostGatherStorage(companion, owner);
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
                    AiCompanionMod.LOGGER.info("Gather recovery: cooling blocked local candidate query={} target={}", query, blockedTarget == null ? "-" : blockedTarget.toShortString());
                    return;
                }
                this.currentTarget = null;
                this.currentTargetFromLocalFrontier = false;
                this.activeVerticalRetryStyle = VerticalRetryStyle.NONE;
                this.activeVerticalRetryEdgeSide = VerticalRetryEdgeSide.NONE;
                this.activeHorizontalFaceDirection = null;
                resetSearchProgressTracker(companion);
                companion.getBehaviorSettings().setLastWorkCycleSummary("gather:retarget");
                AiCompanionMod.LOGGER.info("Gather recovery: retargeting stalled gather target query={} anchor={}", query, this.currentSearchAnchor == null ? "-" : this.currentSearchAnchor.toShortString());
                return;
            }
            companion.getNavigation().startMovingTo(this.currentTarget.getX() + 0.5D, this.currentTarget.getY(), this.currentTarget.getZ() + 0.5D, 1.0D);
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
        StorageDecision storageDecision = this.inventoryController.chooseStorageDecision(companion, owner);
        if (storageDecision == StorageDecision.DELIVER_TO_OWNER && !this.inventoryController.isEmpty()) {
            if (this.inventoryController.deliverToOwner(owner)) {
                companion.getMemorySystem().record(
                    MemoryEventType.OBSERVATION,
                    "Delivered gathered resources to the owner",
                    3,
                    companion.getWorld().getTime(),
                    owner.getBlockPos()
                );
                companion.getMemorySystem().recordActionOutcome(
                    "gather_store_owner",
                    true,
                    companion.getWorld().getTime(),
                    owner.getBlockPos(),
                    "Delivered gathered resources to the owner"
                );
                companion.getBehaviorSettings().setLastWorkCycleSummary("gather:store-owner");
                AiCompanionMod.LOGGER.info("Gather result: delivered resources to owner={}", owner.getName().getString());
            }
        } else if (storageDecision == StorageDecision.STORE_IN_NEARBY_CONTAINER && !this.inventoryController.isEmpty()) {
            storeNearby(companion);
        }
    }

    private void completeTask(CompanionEntity companion, String query, int requestedAmount) {
        int collected = this.inventoryController.countMatchingTarget(query);
        String summary = "Collected " + collected + " " + query + " after requesting " + requestedAmount;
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
        Optional<CompanionTask> followUpTask = buildPostGatherFollowUpTask(
            this.inventoryController.chooseStorageDecision(companion, owner),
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
        StorageDecision storageDecision = inventoryEmpty
            ? this.inventoryController.chooseExpectedPostGatherStorageDecision(companion, owner)
            : this.inventoryController.chooseStorageDecision(companion, owner);
        List<CompanionTask> refreshed = refreshedPostGatherFollowers(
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

    private boolean acquireGatherTarget(CompanionEntity companion, String query, int requestedAmount) {
        Optional<BlockPos> frontierTarget = pollLocalFrontierTarget(companion, this.currentTask);
        if (frontierTarget.isPresent()) {
            this.currentTarget = frontierTarget.get().toImmutable();
            this.currentTargetFromLocalFrontier = true;
            this.missedSearchTicks = 0;
            resetSearchProgressTracker(companion);
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:frontier-target");
            AiCompanionMod.LOGGER.info("Gather dispatch: query={} frontier-target={}", query, this.currentTarget.toShortString());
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
                companion.getNavigation().startMovingTo(this.currentSearchAnchor.getX() + 0.5D, this.currentSearchAnchor.getY(), this.currentSearchAnchor.getZ() + 0.5D, 1.0D);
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
                    this.currentSearchAnchor.toShortString(),
                    this.currentTarget.toShortString()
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
        List<CompanionTask> handoffChain = buildGatherExplorationChain(
            query,
            requestedAmount,
            this.inventoryController.chooseExpectedPostGatherStorageDecision(companion, owner),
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
        for (BlockPos pos : BlockPos.iterateOutwards(anchor, task.searchRadius(), 4, task.searchRadius())) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (matchesResource(task.resourceQuery(), state) && canHarvest(companion, state)) {
                return Optional.of(pos.toImmutable());
            }
        }
        return Optional.empty();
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

    private void harvest(CompanionEntity companion, BlockPos pos, String query) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }

        BlockState state = serverWorld.getBlockState(pos);
        ItemStack expected = resultFor(state);
        if (expected.isEmpty()) {
            return;
        }
        int verifiedSameFaceHarvestDepth = estimateVerifiedSameFaceHarvestDepth(companion, pos);
        boolean broke = serverWorld.breakBlock(pos, true, companion);
        boolean removed = broke && serverWorld.getBlockState(pos).isAir();
        if (!removed) {
            companion.getMemorySystem().recordActionOutcome(
                "gather_" + query,
                false,
                companion.getWorld().getTime(),
                pos,
                "Failed to verify gather block break for " + query
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:failed-break");
            return;
        }
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            "Broke matching gather block for " + query + ": " + expected.getName().getString(),
            3,
            companion.getWorld().getTime(),
            pos
        );
        rememberVerifiedSameFaceHarvest(companion, verifiedSameFaceHarvestDepth);
        if (this.currentTask != null) {
            rememberLocalFrontier(companion, this.currentTask, pos);
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary("gather:harvest");
        AiCompanionMod.LOGGER.info("Gather result: broke matching block query={} at={}", query, pos.toShortString());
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

    private void storeNearby(CompanionEntity companion) {
        BlockPos containerPos = findNearbyContainer(companion);
        if (containerPos == null) {
            companion.getMemorySystem().recordActionOutcome(
                "gather_store_container",
                false,
                companion.getWorld().getTime(),
                companion.getBlockPos(),
                "No reliable nearby container was available for storage"
            );
            return;
        }
        if (companion.squaredDistanceTo(containerPos.getX() + 0.5D, containerPos.getY(), containerPos.getZ() + 0.5D) > 6.25D) {
            companion.getNavigation().startMovingTo(containerPos.getX() + 0.5D, containerPos.getY(), containerPos.getZ() + 0.5D, 1.0D);
            return;
        }
        BlockEntity blockEntity = companion.getWorld().getBlockEntity(containerPos);
        if (!(blockEntity instanceof Inventory inventory)) {
            rememberFailedContainer(companion, containerPos, "stale container");
            return;
        }
        if (this.inventoryController.storeMatchingInInventory(inventory, "", 0)) {
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Stored gathered resources in a nearby container",
                3,
                companion.getWorld().getTime(),
                containerPos
            );
            companion.getMemorySystem().recordActionOutcome(
                "gather_store_container",
                true,
                companion.getWorld().getTime(),
                containerPos,
                "Stored gathered resources in a nearby container"
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("gather:store-container");
        } else {
            rememberFailedContainer(companion, containerPos, "container full or blocked");
            companion.getMemorySystem().recordActionOutcome(
                "gather_store_container",
                false,
                companion.getWorld().getTime(),
                containerPos,
                "Nearby container could not accept carried resources"
            );
        }
    }

    private boolean tryPickupNearbyDrops(CompanionEntity companion, String requestedQuery, int requestedAmount) {
        if (companion.getPerceptionSnapshot().nearbyDroppedItemCount() == 0
            || companion.getPerceptionSnapshot().nearbyHostileCount() > 0
            || companion.getPerceptionSnapshot().isCompanionLowHealth()) {
            return false;
        }

        ItemEntity target = companion.getWorld()
            .getEntitiesByClass(ItemEntity.class, companion.getBoundingBox().expand(6.0D), item -> item.isAlive() && !item.getStack().isEmpty())
            .stream()
            .filter(item -> requestedQuery.isBlank() || matchesRequestedDrop(requestedQuery, item.getStack()))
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
        this.inventoryController.add(recovered);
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
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary("gather:pickup-drop");
        target.discard();
        AiCompanionMod.LOGGER.info("Gather result: recovered dropped item={} query={}", recovered.getName().getString(), requestedQuery);
        return true;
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

    private BlockPos findNearbyContainer(CompanionEntity companion) {
        Optional<BlockPos> shelterAdjacent = companion.getMemorySystem()
            .findNearestPointOfInterest("shelter", companion.getBlockPos(), 24.0D)
            .flatMap(shelter -> companion.getMemorySystem()
                .findNearestPointOfInterest("container", shelter.position(), 10.0D)
                .map(poi -> poi.position().toImmutable()))
            .filter(pos -> !isKnownFailedContainer(companion, pos));
        if (shelterAdjacent.isPresent()) {
            return shelterAdjacent.get();
        }

        Optional<BlockPos> remembered = companion.getMemorySystem()
            .findNearestPointOfInterest("container", companion.getBlockPos(), 16.0D)
            .map(poi -> poi.position().toImmutable())
            .filter(pos -> !isKnownFailedContainer(companion, pos));
        if (remembered.isPresent()) {
            return remembered.get();
        }

        BlockPos center = companion.getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 2, 4))) {
            if (isKnownFailedContainer(companion, pos)) {
                continue;
            }
            BlockEntity blockEntity = companion.getWorld().getBlockEntity(pos);
            if (blockEntity instanceof ChestBlockEntity || blockEntity instanceof BarrelBlockEntity) {
                return pos.toImmutable();
            }
        }
        return null;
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
}











