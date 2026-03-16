package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.behavior.AutonomyLevel;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.GatherController;
import dev.aicompanion.mod.gather.InventoryController;
import dev.aicompanion.mod.gather.StorageDecision;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

public final class ExplorationController {
    private static final long NAVIGATION_IDLE_STALL_TICKS = 40L;
    private static final long ACTIVE_NAVIGATION_STALL_TICKS = 100L;

    private final InventoryController inventoryController;
    private BlockPos currentTarget;
    private long lastArrivalTick;
    private BlockPos lastTarget;
    private final Queue<BlockPos> frontierQueue = new ArrayDeque<>();
    private BlockPos lastProgressPos;
    private long lastProgressTick;
    private int consecutiveUnreachableTargets;

    public ExplorationController(InventoryController inventoryController) {
        this.inventoryController = inventoryController;
    }

    public void tick(CompanionEntity companion) {
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.EXPLORE_AREA) {
            resetTransientState();
            return;
        }

        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null || companion.isInFirstContactSequence()) {
            return;
        }

        boolean leadMode = companion.getBehaviorSettings().isRequestedLeadMode();
        int roamRadius = tunedRoamRadius(companion);
        BlockPos anchor = selectAnchor(companion, owner);
        long gameTime = companion.getWorld().getTime();
        if (!companion.getBlockPos().isWithinDistance(anchor, roamRadius + 6.0D)) {
            abortExploration(companion, leadMode, "Moved too far from the exploration anchor", gameTime);
            return;
        }

        if (leadMode && companion.squaredDistanceTo(owner) > 196.0D) {
            companion.getNavigation().startMovingTo(owner, 1.08D);
            companion.getBehaviorSettings().setLastWorkCycleSummary("lead:regroup");
            resetProgressTracker(companion.getBlockPos(), gameTime);
            return;
        }

        if (this.currentTarget == null) {
            replenishFrontier(anchor, roamRadius);
            this.currentTarget = leadMode
                ? selectLeadTarget(companion, owner, anchor, roamRadius).orElse(anchor.toImmutable())
                : selectExplorationTarget(companion, anchor, roamRadius).orElse(anchor.toImmutable());
            this.lastTarget = this.currentTarget.toImmutable();
            resetProgressTracker(companion.getBlockPos(), gameTime);
            AiCompanionMod.LOGGER.info("Exploration dispatch: target={}", this.currentTarget.toShortString());
        }

        double distanceSq = companion.squaredDistanceTo(this.currentTarget.getX() + 0.5D, this.currentTarget.getY(), this.currentTarget.getZ() + 0.5D);
        if (distanceSq <= 6.25D) {
            String requestedTarget = companion.getBehaviorSettings().getRequestedExplorationTarget();
            boolean foundUsefulAnchor = companion.getMemorySystem().snapshotPointsOfInterest().stream()
                .anyMatch(poi -> isUsefulPoi(poi, this.currentTarget, 10));
            boolean foundSemanticLead = hasExplorationLead(companion, this.currentTarget, requestedTarget);
            boolean foundLead = foundUsefulAnchor || foundSemanticLead;
            if (gameTime - this.lastArrivalTick >= 60L) {
                this.lastArrivalTick = gameTime;
                this.consecutiveUnreachableTargets = 0;
                String outcomeKey = explorationOutcomeKey(requestedTarget, foundLead);
                String summary = explorationSummary(requestedTarget, foundLead, this.currentTarget);
                companion.getMemorySystem().recordActionOutcome(
                    outcomeKey,
                    foundLead,
                    gameTime,
                    this.currentTarget,
                    summary
                );
                companion.getMemorySystem().record(
                    MemoryEventType.OBSERVATION,
                    summary,
                    foundLead ? 2 : 1,
                    gameTime,
                    this.currentTarget
                );
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    leadMode
                        ? (foundLead
                            ? "lead:found:" + explorationTargetLabel(requestedTarget)
                            : "lead:advanced:" + explorationTargetLabel(requestedTarget))
                        : (foundLead
                            ? "explore:found:" + explorationTargetLabel(requestedTarget)
                            : "explore:empty:" + explorationTargetLabel(requestedTarget))
                );
                if (!foundLead) {
                    companion.getMemorySystem().rememberPointOfInterest("empty_sector", "scouted empty sector", this.currentTarget, gameTime);
                }
                companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(foundLead, summary);
            }
            if (leadMode) {
                this.currentTarget = null;
                resetProgressTracker(companion.getBlockPos(), gameTime);
                return;
            }
            String followUpResource = gatherFollowUpTarget(requestedTarget, foundLead);
            if (!followUpResource.isBlank()) {
                refreshPendingGatherStorageCarryOver(companion, owner, gameTime);
                int resumeAmount = gatherResumeAmount(
                    companion.getBehaviorSettings().getRequestedResource(),
                    companion.getBehaviorSettings().getRequestedResourceAmount(),
                    followUpResource
                );
                companion.getBehaviorSettings().setRequestedExplorationTarget("");
                companion.getBehaviorSettings().setRequestedLeadMode(false);
                companion.getBehaviorSettings().setRequestedResource(followUpResource);
                companion.getBehaviorSettings().setRequestedResourceAmount(resumeAmount);
                companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.GATHER_RESOURCE);
                companion.getBehaviorSettings().setLastWorkCycleSummary("explore:chain-gather:" + followUpResource);
                this.currentTarget = null;
                resetProgressTracker(companion.getBlockPos(), gameTime);
                return;
            }
            if (!queueAutostoreIfNeeded(companion)) {
                companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.OBSERVE_WORLD);
                companion.getBehaviorSettings().setRequestedExplorationTarget("");
            }
            this.currentTarget = null;
            resetProgressTracker(companion.getBlockPos(), gameTime);
            return;
        }

        double progressSq = this.lastProgressPos == null ? Double.MAX_VALUE : companion.getBlockPos().getSquaredDistance(this.lastProgressPos);
        boolean navigationIdle = companion.getNavigation().isIdle();
        if (hasExplorationProgress(progressSq)) {
            resetProgressTracker(companion.getBlockPos(), gameTime);
        } else if (shouldRetargetAfterStall(gameTime - this.lastProgressTick, navigationIdle)) {
            handleUnreachableTarget(companion, leadMode, gameTime);
            return;
        }

        companion.getNavigation().startMovingTo(this.currentTarget.getX() + 0.5D, this.currentTarget.getY(), this.currentTarget.getZ() + 0.5D, 1.05D);
    }

    static boolean hasExplorationProgress(double movedDistanceSq) {
        return movedDistanceSq >= 4.0D;
    }

    static boolean shouldRetargetAfterStall(long stalledTicks, boolean navigationIdle) {
        return stalledTicks >= (navigationIdle ? NAVIGATION_IDLE_STALL_TICKS : ACTIVE_NAVIGATION_STALL_TICKS);
    }

    static boolean shouldAbortExplorationAfterFailures(int failureCount, boolean leadMode) {
        return failureCount >= (leadMode ? 2 : 3);
    }

    private void handleUnreachableTarget(CompanionEntity companion, boolean leadMode, long gameTime) {
        if (this.currentTarget == null) {
            return;
        }
        String requestedTarget = companion.getBehaviorSettings().getRequestedExplorationTarget();
        String label = explorationTargetLabel(requestedTarget);
        String summary = "Could not reach nearby " + label + " sector around " + this.currentTarget.toShortString();
        companion.getMemorySystem().recordActionOutcome(
            explorationFailureOutcomeKey(requestedTarget),
            false,
            gameTime,
            this.currentTarget,
            summary
        );
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            summary,
            3,
            gameTime,
            this.currentTarget
        );
        companion.getMemorySystem().rememberPointOfInterest("failed_explore_target", "stalled " + label + " sector", this.currentTarget, gameTime);
        companion.getNavigation().stop();
        this.consecutiveUnreachableTargets++;
        if (shouldAbortExplorationAfterFailures(this.consecutiveUnreachableTargets, leadMode)) {
            abortExploration(companion, leadMode, summary, gameTime);
            return;
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary((leadMode ? "lead:retry:" : "explore:retry:") + label);
        this.lastTarget = this.currentTarget.toImmutable();
        this.currentTarget = null;
        resetProgressTracker(companion.getBlockPos(), gameTime);
    }

    private void abortExploration(CompanionEntity companion, boolean leadMode, String summary, long gameTime) {
        BlockPos failurePos = this.currentTarget == null ? companion.getBlockPos() : this.currentTarget;
        String requestedTarget = companion.getBehaviorSettings().getRequestedExplorationTarget();
        String label = explorationTargetLabel(requestedTarget);
        boolean gatherEscalationHead = companion.getTaskQueue().peek()
            .map(task -> "gather-escalation".equals(task.source()))
            .orElse(false);
        companion.getMemorySystem().recordActionOutcome(
            explorationFailureOutcomeKey(requestedTarget),
            false,
            gameTime,
            failurePos,
            summary
        );
        companion.getMemorySystem().record(
            MemoryEventType.OBSERVATION,
            summary,
            4,
            gameTime,
            failurePos
        );
        companion.getBehaviorSettings().setRequestedExplorationTarget("");
        companion.getBehaviorSettings().setRequestedLeadMode(false);
        if (gatherEscalationHead) {
            companion.getTaskQueue().replaceFollowers(
                gatherEscalationFollowersToPreserve(companion.getTaskQueue().snapshot().stream().skip(1).toList()),
                gameTime,
                "gather-explore-abort"
            );
            companion.getBehaviorSettings().setRequestedResource("");
            companion.getBehaviorSettings().setRequestedResourceAmount(0);
        }
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, summary);
        companion.getBehaviorSettings().setLastWorkCycleSummary((leadMode ? "lead:failed:" : "explore:failed:") + label);
        companion.getBehaviorSettings().setCurrentDirective(leadMode ? CompanionDirective.FOLLOW_PLAYER : CompanionDirective.OBSERVE_WORLD);
        companion.getMemorySystem().setActionCooldown("explore_area", gameTime + 160L);
        resetTransientState();
    }

    private void resetProgressTracker(BlockPos currentPos, long gameTime) {
        this.lastProgressPos = currentPos == null ? null : currentPos.toImmutable();
        this.lastProgressTick = gameTime;
    }

    private void resetTransientState() {
        this.currentTarget = null;
        this.lastProgressPos = null;
        this.lastProgressTick = 0L;
        this.frontierQueue.clear();
        this.consecutiveUnreachableTargets = 0;
    }

    private Optional<BlockPos> selectLeadTarget(CompanionEntity companion, ServerPlayerEntity owner, BlockPos anchor, int roamRadius) {
        String requestedTarget = companion.getBehaviorSettings().getRequestedExplorationTarget();
        if (!requestedTarget.isBlank()) {
            Optional<BlockPos> semanticTarget = selectExplorationTarget(companion, anchor, roamRadius);
            if (semanticTarget.isPresent()) {
                return semanticTarget.map(BlockPos::toImmutable);
            }
        }

        double yawRadians = Math.toRadians(owner.getYaw());
        int leadDistance = MathHelper.clamp(roamRadius / 2, 5, 9);
        BlockPos ahead = owner.getBlockPos().add(
            -MathHelper.floor(Math.sin(yawRadians) * leadDistance),
            0,
            MathHelper.floor(Math.cos(yawRadians) * leadDistance)
        );
        return Optional.of(ahead.toImmutable());
    }

    private Optional<BlockPos> selectExplorationTarget(CompanionEntity companion, BlockPos anchor, int roamRadius) {
        String requestedTarget = companion.getBehaviorSettings().getRequestedExplorationTarget();
        Optional<BlockPos> poiTarget = companion.getMemorySystem().snapshotPointsOfInterest().stream()
            .filter(poi -> isUsefulPoi(poi, anchor, roamRadius))
            .filter(poi -> requestedTarget.isBlank() || poiMatchesSearchTarget(poi, requestedTarget))
            .filter(poi -> this.lastTarget == null || !poi.position().equals(this.lastTarget))
            .min(Comparator
                .comparingInt((PointOfInterestMemory poi) -> poi.sightings())
                .thenComparingDouble(poi -> poi.position().getSquaredDistance(companion.getBlockPos())))
            .map(PointOfInterestMemory::position);
        if (poiTarget.isPresent()) {
            return poiTarget.map(BlockPos::toImmutable);
        }

        while (!this.frontierQueue.isEmpty()) {
            BlockPos next = this.frontierQueue.poll();
            if (next != null
                && (this.lastTarget == null || !next.equals(this.lastTarget))
                && companion.getMemorySystem().findNearestPointOfInterest("empty_sector", next, 6.0D).isEmpty()
                && companion.getMemorySystem().findNearestPointOfInterest("failed_explore_target", next, 6.0D).isEmpty()
                && matchesSectorTarget(companion, next, requestedTarget)) {
                return Optional.of(next.toImmutable());
            }
        }

        long worldTime = companion.getWorld().getTime();
        float angle = (worldTime + companion.getId() * 31L + (this.lastTarget == null ? 0L : this.lastTarget.asLong())) % 360L;
        double radians = Math.toRadians(angle);
        int distance = MathHelper.clamp(roamRadius - 4, 8, roamRadius);
        BlockPos generated = anchor.add(
            MathHelper.floor(Math.cos(radians) * distance),
            0,
            MathHelper.floor(Math.sin(radians) * distance)
        );
        return Optional.of(generated.toImmutable());
    }

    private boolean isUsefulPoi(PointOfInterestMemory poi, BlockPos ownerPos, int roamRadius) {
        if (!poi.position().isWithinDistance(ownerPos, roamRadius)) {
            return false;
        }
        return switch (poi.kind()) {
            case "container", "workstation", "farm", "hazard_edge" -> true;
            default -> false;
        };
    }

    private void replenishFrontier(BlockPos center, int roamRadius) {
        if (!this.frontierQueue.isEmpty()) {
            return;
        }
        int distance = MathHelper.clamp(roamRadius - 5, 8, roamRadius);
        for (int i = 0; i < 8; i++) {
            double radians = Math.toRadians(i * 45.0D);
            BlockPos frontier = center.add(
                MathHelper.floor(Math.cos(radians) * distance),
                0,
                MathHelper.floor(Math.sin(radians) * distance)
            );
            this.frontierQueue.add(frontier.toImmutable());
        }
    }

    private BlockPos selectAnchor(CompanionEntity companion, ServerPlayerEntity owner) {
        Optional<BlockPos> shelterAnchor = companion.getMemorySystem()
            .findNearestPointOfInterest("shelter", owner.getBlockPos(), preferredHomeAnchorRange(companion))
            .map(PointOfInterestMemory::position)
            .filter(pos -> companion.getHabitAnalyzer().snapshot().baseAffinity() >= 0.45D
                || "settled".equals(companion.getHabitAnalyzer().snapshot().homeStyle())
                || pos.isWithinDistance(owner.getBlockPos(), 12.0D));
        return shelterAnchor.orElse(owner.getBlockPos()).toImmutable();
    }

    private boolean poiMatchesSearchTarget(PointOfInterestMemory poi, String requestedTarget) {
        return switch (requestedTarget) {
            case "village" -> "merchant".equals(poi.kind()) || "workstation".equals(poi.kind()) || "container".equals(poi.kind());
            case "cave" -> "hazard_edge".equals(poi.kind());
            case "forest", "wood" -> "farm".equals(poi.kind()) || "container".equals(poi.kind()) || "workstation".equals(poi.kind());
            case "coal", "stone", "dirt", "sand" -> "hazard_edge".equals(poi.kind()) || "container".equals(poi.kind()) || "workstation".equals(poi.kind());
            case "food" -> "farm".equals(poi.kind()) || "container".equals(poi.kind());
            case "utility" -> "workstation".equals(poi.kind()) || "container".equals(poi.kind());
            default -> true;
        };
    }

    static boolean hasExplorationLeadForTest(CompanionEntity companion, BlockPos center, String requestedTarget) {
        return hasExplorationLead(companion, center, requestedTarget);
    }

    private static boolean hasExplorationLead(CompanionEntity companion, BlockPos center, String requestedTarget) {
        if (requestedTarget == null || requestedTarget.isBlank()) {
            return false;
        }
        return switch (requestedTarget) {
            case "village" -> scoreVillageSector(companion, center) > 0;
            case "cave" -> scoreCaveSector(companion, center) > 0;
            case "forest", "wood" -> scoreForestSector(companion, center) > 0;
            case "coal", "stone", "dirt", "sand" -> scoreResourceSector(companion, center, requestedTarget) > 0;
            case "food" -> scoreFoodSector(companion, center) > 0;
            case "utility" -> scoreUtilitySector(companion, center) > 0;
            default -> false;
        };
    }

    static String gatherFollowUpTargetForTest(String requestedTarget, boolean foundLead) {
        return gatherFollowUpTarget(requestedTarget, foundLead);
    }

    static int gatherResumeAmountForTest(String existingRequestedResource, int existingRequestedAmount, String followUpResource) {
        return gatherResumeAmount(existingRequestedResource, existingRequestedAmount, followUpResource);
    }

    static java.util.List<String> refreshPendingGatherStorageFollowersForTest(java.util.List<String> followerSpecs, StorageDecision decision, boolean inventoryEmpty) {
        return GatherController.refreshPendingPostGatherFollowersForCarryOver(
            followerSpecs.stream()
                .map(spec -> {
                    String[] parts = spec.split("@", 2);
                    String actionId = parts[0];
                    String source = parts.length > 1 ? parts[1] : "test";
                    return new CompanionTask(actionId, "test", source, new com.google.gson.JsonObject(), 0L, "");
                })
                .toList(),
            decision,
            inventoryEmpty,
            0L
        ).stream().map(task -> task.actionId() + "@" + task.source()).toList();
    }

    static List<String> gatherEscalationFollowersToPreserveForTest(List<String> actionSpecs) {
        return gatherEscalationFollowersToPreserve(actionSpecs.stream()
            .map(spec -> {
                String[] parts = spec.split("@", 2);
                String actionId = parts[0];
                String source = parts.length > 1 ? parts[1] : "test";
                return new CompanionTask(actionId, "test", source, new com.google.gson.JsonObject(), 0L, "");
            })
            .toList()).stream()
            .map(task -> task.actionId() + "@" + task.source())
            .toList();
    }

    private void refreshPendingGatherStorageCarryOver(CompanionEntity companion, ServerPlayerEntity owner, long gameTime) {
        List<CompanionTask> followers = companion.getTaskQueue().snapshot().stream().skip(1).toList();
        if (followers.stream().noneMatch(task -> "gather-followup-pending".equals(task.source()))) {
            return;
        }
        List<CompanionTask> refreshed = GatherController.refreshPendingPostGatherFollowersForCarryOver(
            followers,
            this.inventoryController.chooseExpectedPostGatherStorageDecision(companion, owner),
            this.inventoryController.isEmpty(),
            gameTime
        );
        if (!sameFollowerChain(followers, refreshed)) {
            companion.getTaskQueue().replaceFollowers(refreshed, gameTime, "refresh-gather-followup-explore");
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

    private static String gatherFollowUpTarget(String requestedTarget, boolean foundLead) {
        if (!foundLead || requestedTarget == null || requestedTarget.isBlank()) {
            return "";
        }
        return switch (requestedTarget) {
            case "forest" -> "wood";
            case "wood", "coal", "stone", "dirt", "sand", "food", "utility" -> requestedTarget;
            default -> "";
        };
    }

    private static int gatherResumeAmount(String existingRequestedResource, int existingRequestedAmount, String followUpResource) {
        if (followUpResource == null || followUpResource.isBlank()) {
            return 1;
        }
        if (existingRequestedResource != null
            && existingRequestedResource.equals(followUpResource)
            && existingRequestedAmount > 0) {
            return existingRequestedAmount;
        }
        return 1;
    }

    private static List<CompanionTask> gatherEscalationFollowersToPreserve(List<CompanionTask> queuedFollowers) {
        return queuedFollowers.stream()
            .filter(task -> ("DELIVER_ITEMS_TO_PLAYER".equals(task.actionId()) || "STORE_ITEMS_IN_CONTAINER".equals(task.actionId()))
                && !"gather-followup-pending".equals(task.source()))
            .limit(1)
            .toList();
    }

    private boolean matchesSectorTarget(CompanionEntity companion, BlockPos center, String requestedTarget) {
        if (requestedTarget == null || requestedTarget.isBlank()) {
            return true;
        }
        return switch (requestedTarget) {
            case "village" -> scoreVillageSector(companion, center) > 0;
            case "cave" -> scoreCaveSector(companion, center) > 0;
            case "forest", "wood" -> scoreForestSector(companion, center) > 0;
            case "coal", "stone", "dirt", "sand" -> scoreResourceSector(companion, center, requestedTarget) > 0;
            case "food" -> scoreFoodSector(companion, center) > 0;
            case "utility" -> scoreUtilitySector(companion, center) > 0;
            default -> true;
        };
    }

    private static int scoreVillageSector(CompanionEntity companion, BlockPos center) {
        int score = 0;
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 2, 4))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (state.isOf(Blocks.CRAFTING_TABLE)
                || state.isOf(Blocks.SMITHING_TABLE)
                || state.isOf(Blocks.BLAST_FURNACE)
                || state.isOf(Blocks.BARREL)
                || state.isOf(Blocks.CHEST)
                || state.isOf(Blocks.BELL)) {
                score++;
            }
        }
        return score;
    }

    private static int scoreCaveSector(CompanionEntity companion, BlockPos center) {
        int score = 0;
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -3, -4), center.add(4, 1, 4))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if ((state.isAir() && !companion.getWorld().getBlockState(pos.down()).isAir())
                || state.isOf(Blocks.CAVE_AIR)
                || state.isOf(Blocks.LAVA)
                || state.isOf(Blocks.WATER)) {
                score++;
            }
        }
        return score;
    }

    private static int scoreForestSector(CompanionEntity companion, BlockPos center) {
        int score = 0;
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 6, 4))) {
            if (companion.getWorld().getBlockState(pos).isIn(BlockTags.LOGS)) {
                score++;
            }
        }
        return score;
    }

    private static int scoreResourceSector(CompanionEntity companion, BlockPos center, String target) {
        int score = 0;
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -3, -4), center.add(4, 3, 4))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (("coal".equals(target) && (state.isOf(Blocks.COAL_ORE) || state.isOf(Blocks.DEEPSLATE_COAL_ORE)))
                || ("stone".equals(target) && (state.isOf(Blocks.STONE) || state.isOf(Blocks.COBBLESTONE)))
                || ("dirt".equals(target) && (state.isOf(Blocks.DIRT) || state.isOf(Blocks.GRASS_BLOCK)))
                || ("sand".equals(target) && (state.isOf(Blocks.SAND) || state.isOf(Blocks.RED_SAND)))) {
                score++;
            }
        }
        return score;
    }

    private static int scoreFoodSector(CompanionEntity companion, BlockPos center) {
        int score = 0;
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 2, 4))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (state.isOf(Blocks.WHEAT) || state.isOf(Blocks.CARROTS) || state.isOf(Blocks.POTATOES) || state.isOf(Blocks.BEETROOTS)) {
                score++;
            }
        }
        return score;
    }

    private static int scoreUtilitySector(CompanionEntity companion, BlockPos center) {
        int score = 0;
        for (BlockPos pos : BlockPos.iterate(center.add(-4, -1, -4), center.add(4, 2, 4))) {
            BlockState state = companion.getWorld().getBlockState(pos);
            if (state.isOf(Blocks.CRAFTING_TABLE)
                || state.isOf(Blocks.FURNACE)
                || state.isOf(Blocks.CHEST)
                || state.isOf(Blocks.BARREL)) {
                score++;
            }
        }
        return score;
    }

    private boolean queueAutostoreIfNeeded(CompanionEntity companion) {
        if ("empty".equals(companion.getBehaviorSettings().getLastInventorySummary())) {
            return false;
        }
        boolean hasNearbyContainer = companion.getMemorySystem().findNearestPointOfInterest("container", companion.getBlockPos(), 12.0D).isPresent()
            || companion.getMemorySystem()
                .findNearestPointOfInterest("shelter", companion.getBlockPos(), 20.0D)
                .flatMap(shelter -> companion.getMemorySystem().findNearestPointOfInterest("container", shelter.position(), 10.0D))
                .isPresent();
        if (!hasNearbyContainer) {
            return false;
        }
        companion.getBehaviorSettings().setRequestedExplorationTarget("");
        companion.getBehaviorSettings().setRequestedInventoryAction("store_in_container");
        companion.getBehaviorSettings().setRequestedInventoryTarget("");
        companion.getBehaviorSettings().setRequestedInventoryAmount(0);
        companion.getBehaviorSettings().setRequestedInventoryContainerType("");
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.INVENTORY_ASSIST);
        return true;
    }

    private String explorationOutcomeKey(String requestedTarget, boolean foundUsefulAnchor) {
        String suffix = foundUsefulAnchor ? "found" : "empty";
        String label = explorationTargetLabel(requestedTarget);
        if ("area".equals(label)) {
            return foundUsefulAnchor ? "explore_area" : "explore_empty_sector";
        }
        return "explore_target_" + label + "_" + suffix;
    }

    private String explorationFailureOutcomeKey(String requestedTarget) {
        String label = explorationTargetLabel(requestedTarget);
        if ("area".equals(label)) {
            return "explore_unreachable_sector";
        }
        return "explore_target_" + label + "_unreachable";
    }

    private String explorationSummary(String requestedTarget, boolean foundUsefulAnchor, BlockPos targetPos) {
        String label = explorationTargetLabel(requestedTarget);
        if ("area".equals(label)) {
            return foundUsefulAnchor
                ? "Finished scouting nearby area around " + targetPos.toShortString()
                : "Scouted a nearby sector around " + targetPos.toShortString() + " but found little worth revisiting";
        }
        return foundUsefulAnchor
            ? "Scouted nearby " + label + " sector around " + targetPos.toShortString() + " and found a usable lead"
            : "Scouted nearby " + label + " sector around " + targetPos.toShortString() + " but found no strong lead yet";
    }

    private String explorationTargetLabel(String requestedTarget) {
        if (requestedTarget == null || requestedTarget.isBlank()) {
            return "area";
        }
        return switch (requestedTarget) {
            case "village", "cave", "forest", "wood", "coal", "stone", "dirt", "sand", "food", "utility" -> requestedTarget;
            default -> "area";
        };
    }

    private int tunedRoamRadius(CompanionEntity companion) {
        int base = companion.getBehaviorSettings().getAutonomy() == AutonomyLevel.INDEPENDENT ? 32 : 18;
        if ("mobile".equals(companion.getHabitAnalyzer().snapshot().explorationStyle())) {
            base += 4;
        }
        if (companion.getHabitAnalyzer().snapshot().baseAffinity() >= 0.55D) {
            base -= 3;
        }
        return MathHelper.clamp(base, 14, 36);
    }

    private double preferredHomeAnchorRange(CompanionEntity companion) {
        return "settled".equals(companion.getHabitAnalyzer().snapshot().homeStyle()) ? 40.0D : 24.0D;
    }
}




