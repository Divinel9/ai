package dev.aicompanion.mod.skill.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import dev.aicompanion.mod.navigation.GoalModel;
import dev.aicompanion.mod.navigation.RecoveryPlanner;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillManifest;
import dev.aicompanion.mod.skill.SkillResult;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.LadderBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Optional;
import java.util.UUID;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Move to target coordinates or a named waypoint/POI.
 *
 * <p>Fixes applied:
 * <ul>
 *   <li>Smaller arrival threshold so adjacent blocks do not instantly count as arrived</li>
 *   <li>Context-aware target resolution ({@code x/y/z}, {@code target}, {@code waypoint}, {@code destination})</li>
 *   <li>Standable approach-position selection when the requested target block itself is not walkable</li>
 * </ul>
 */
public final class GotoSkill implements Skill {

    private static final double ARRIVAL_HORIZONTAL_DISTANCE_SQ = 1.0D; // within 1 block horizontally
    private static final double ARRIVAL_VERTICAL_DELTA = 1.25D;
    private static final int EXECUTION_TIMEOUT_TICKS = 600;

    private static final int STUCK_REROUTE_TICKS = 20;
    private static final int STUCK_JUMP_TICKS = 35;
    private static final int STUCK_BREAK_TICKS = 50;
    private static final int STUCK_SWEEP_TICKS = 80;
    private static final int MAX_REPATH_ATTEMPTS = 2;

    private static final int DOOR_CLOSE_DELAY = 30;
    private static final double LADDER_CLIMB_SPEED = 0.12;
    private static final double SWIM_SPEED = 0.04;
    private static final double SWIM_SURFACE_THRESHOLD = 0.3;

    private static final int ENTITY_RETRACK_INTERVAL = 10; // re-resolve entity pos every 10 ticks
    private static final double ENTITY_SEARCH_RANGE_SQ = 2500.0; // 50 blocks

    private final BlockPos requestedTarget;
    private BlockPos resolvedTarget;
    private BlockPos navigationTarget;
    private GoalModel goalModel;
    private final RecoveryPlanner recoveryPlanner = new RecoveryPlanner();

    /** UUID of the entity we are tracking (villager, pig, etc.). Null when target is a position. */
    private UUID trackedEntityUuid;
    /** Entity type name used for initial search, kept for re-search if entity despawns. */
    private String trackedEntityName;

    private Vec3d lastPos = Vec3d.ZERO;
    private int stationaryTicks;
    private int repathCount;
    private int totalTicks;
    private double initialDistanceSq = -1.0;

    private BlockPos openedDoorPos;
    private int doorCloseCountdown;

    public GotoSkill(int x, int y, int z) {
        this.requestedTarget = new BlockPos(x, y, z);
    }

    public static GotoSkill fromWaypoint(String waypointName, BlockPos fromPos) {
        if (waypointName == null || waypointName.isBlank() || fromPos == null) {
            return null;
        }
        Optional<PointOfInterestMemory.PoiMatch> match =
            PointOfInterestMemory.findNearestPoi(fromPos, waypointName.toLowerCase(java.util.Locale.ROOT));
        if (match.isPresent()) {
            BlockPos pos = match.get().position();
            return new GotoSkill(pos.getX(), pos.getY(), pos.getZ());
        }
        return null;
    }

    @Override
    public String name() {
        return "goto";
    }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("goto")
            .controls(ControlLane.MOVE, ControlLane.LOOK)
            .timeoutTicks(EXECUTION_TIMEOUT_TICKS)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.STUCK, FailureCode.NO_PATH)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        return tick(companion, SkillContext.legacy());
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        this.totalTicks++;

        if (this.totalTicks > EXECUTION_TIMEOUT_TICKS) {
            recordRouteOutcome(companion, false, "timeout");
            return SkillResult.failed(FailureCode.TIMEOUT, "timeout reaching target", true);
        }

        BlockPos targetPos = resolveTarget(companion, ctx);
        if (targetPos == null) {
            return SkillResult.failed(FailureCode.NO_PATH, "goto_missing_target", false);
        }
        BlockPos navPos = resolveNavigationTarget(companion.getWorld(), targetPos);
        if (navPos == null) {
            return SkillResult.failed(FailureCode.NO_PATH, "no standable position near target", true);
        }

        if (hasArrived(companion, navPos)) {
            companion.getNavigation().stop();
            recordRouteOutcome(companion, true, null);
            return SkillResult.success("arrived at " + targetPos.toShortString());
        }

        tickDoorClose(companion.getWorld());
        tickLadder(companion, targetPos);
        tickSwim(companion, targetPos);
        tickDoorDetection(companion);

        if (companion.getPos().squaredDistanceTo(this.lastPos) < 0.01D) {
            this.stationaryTicks++;
        } else {
            this.stationaryTicks = 0;
            this.lastPos = companion.getPos();
        }

        // Use RecoveryPlanner for stuck-handling when we have a GoalModel and ServerWorld
        if (this.stationaryTicks > 0 && this.stationaryTicks % 15 == 0
                && this.goalModel != null && companion.getWorld() instanceof ServerWorld sw) {
            RecoveryPlanner.RecoveryPlan plan = this.recoveryPlanner.diagnose(
                companion, this.goalModel, this.stationaryTicks, sw);

            switch (plan.action()) {
                case REPATH -> startNavigation(companion, navPos, 1.08);
                case LATERAL_SIDESTEP -> {
                    if (plan.targetAdjustment() != null) {
                        startNavigation(companion, plan.targetAdjustment(), 1.1);
                    }
                }
                case VERTICAL_UNSTUCK -> {
                    companion.jump();
                    startNavigation(companion, navPos, 1.12);
                }
                case BREAK_OBSTACLE -> {
                    if (plan.targetAdjustment() != null) {
                        tryBreakBlock(companion, sw, plan.targetAdjustment());
                    } else {
                        tryBreakObstacleToward(companion, navPos);
                    }
                }
                case PLACE_BRIDGE -> {
                    // Future: place block at gap position. For now, try repath.
                    startNavigation(companion, navPos, 1.16);
                }
                case RETREAT_AND_RETRY -> {
                    this.repathCount++;
                    if (plan.targetAdjustment() != null) {
                        startNavigation(companion, plan.targetAdjustment(), 1.12);
                    }
                }
                case GOAL_RELAXATION -> {
                    // Accept "near" the goal instead of exact
                    this.goalModel = new GoalModel.GoalNear(
                        this.goalModel.resolve(companion, sw), 3.0);
                }
                case GIVE_UP -> {
                    recordRouteOutcome(companion, false, plan.reason());
                    return SkillResult.failed(FailureCode.STUCK, plan.reason(), true);
                }
            }
        }
        // Fallback stuck-handling for when GoalModel is not set (legacy path)
        else if (this.goalModel == null) {
            if (this.stationaryTicks == STUCK_REROUTE_TICKS) {
                startNavigation(companion, navPos, 1.08);
            } else if (this.stationaryTicks == STUCK_JUMP_TICKS) {
                companion.jump();
                startNavigation(companion, navPos, 1.12);
            } else if (this.stationaryTicks == STUCK_BREAK_TICKS) {
                if (!tryBreakObstacleToward(companion, navPos)) {
                    startNavigation(companion, navPos, 1.16);
                }
            } else if (this.stationaryTicks >= STUCK_SWEEP_TICKS) {
                this.repathCount++;
                if (this.repathCount > MAX_REPATH_ATTEMPTS) {
                    recordRouteOutcome(companion, false, "stuck after retries");
                    return SkillResult.failed(FailureCode.STUCK, "stuck after retries", true);
                }
                if (!sweepToWalkable(companion)) {
                    recordRouteOutcome(companion, false, "no walkable path");
                    return SkillResult.failed(FailureCode.NO_PATH, "stuck_no_walkable_path", true);
                }
                this.stationaryTicks = 0;
                this.lastPos = companion.getPos();
            }
        }

        if (this.stationaryTicks == 0 || this.stationaryTicks % 10 == 0) {
            startNavigation(companion, navPos, 1.0);
        }

        double horizDistSq = horizontalDistanceSq(companion, navPos);
        if (this.initialDistanceSq < 0) {
            this.initialDistanceSq = horizDistSq;
        }
        float progress = -1f;
        if (this.initialDistanceSq > 1.0) {
            progress = Math.max(0f, Math.min(1f,
                1f - (float)(Math.sqrt(horizDistSq) / Math.sqrt(this.initialDistanceSq))));
        }
        return new SkillResult(SkillResult.Status.RUNNING, null,
            "moving to " + targetPos.toShortString() + " dist=" + Math.round(Math.sqrt(horizDistSq)),
            progress, false);
    }

    @Override
    public void cancel(CompanionEntity companion, SkillContext ctx, FailureCode reason) {
        companion.getNavigation().stop();
        if (this.openedDoorPos != null) {
            tickDoorClose(companion.getWorld());
        }
        this.totalTicks = 0;
        this.stationaryTicks = 0;
        this.repathCount = 0;
        this.initialDistanceSq = -1.0;
    }

    /**
     * Records route outcome to MemoryFacade for route heatmap learning.
     */
    private void recordRouteOutcome(CompanionEntity companion, boolean success, String failReason) {
        try {
            var brain = companion.getBrainV2();
            if (brain == null || brain.memoryFacade() == null) return;
            var facade = brain.memoryFacade();
            if (success) {
                facade.recordRouteSuccess(companion.getBlockPos(),
                    this.resolvedTarget != null ? this.resolvedTarget : this.requestedTarget,
                    System.currentTimeMillis());
            } else {
                facade.recordRouteFailure(companion.getBlockPos(), failReason);
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[GotoSkill] Swallowed exception", ignored);
        }
    }

    private void startNavigation(CompanionEntity companion, BlockPos navTarget, double speed) {
        companion.getNavigation().startMovingTo(
            navTarget.getX() + 0.5,
            navTarget.getY(),
            navTarget.getZ() + 0.5,
            speed
        );
    }

    private BlockPos resolveTarget(CompanionEntity companion, SkillContext ctx) {
        // If tracking a live entity, periodically re-resolve its position
        if (this.trackedEntityUuid != null && this.totalTicks % ENTITY_RETRACK_INTERVAL == 0) {
            BlockPos livePos = resolveTrackedEntityPos(companion);
            if (livePos != null) {
                this.resolvedTarget = livePos;
                this.navigationTarget = null; // force nav-target recalc
            }
            // If entity disappeared, try re-search by name
            if (livePos == null && this.trackedEntityName != null) {
                EntitySearchResult reSearch = findNearbyEntity(companion, this.trackedEntityName);
                if (reSearch != null) {
                    this.trackedEntityUuid = reSearch.uuid;
                    this.resolvedTarget = reSearch.pos;
                    this.navigationTarget = null;
                    if (this.goalModel instanceof GoalModel.GoalEntity) {
                        this.goalModel = new GoalModel.GoalEntity(reSearch.uuid, 3.0);
                    }
                }
            }
        }

        if (this.resolvedTarget != null) {
            return this.resolvedTarget;
        }

        // Build GoalModel from context args if possible
        if (this.goalModel == null) {
            this.goalModel = buildGoalModel(companion, ctx);
        }

        BlockPos fromContext = resolveTargetFromContext(companion, ctx);
        if (fromContext != null) {
            this.resolvedTarget = clampToGround(companion.getWorld(), fromContext).toImmutable();
            return this.resolvedTarget;
        }

        // Fallback: if requestedTarget is the default (0,64,0) from missing args, fail instead
        if (this.requestedTarget.getX() == 0 && this.requestedTarget.getZ() == 0) {
            return null; // will trigger "goto_missing_target" failure
        }

        this.resolvedTarget = clampToGround(companion.getWorld(), this.requestedTarget).toImmutable();
        return this.resolvedTarget;
    }

    /**
     * Resolve the current position of the tracked entity by UUID.
     */
    private BlockPos resolveTrackedEntityPos(CompanionEntity companion) {
        if (this.trackedEntityUuid == null) return null;
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) return null;
        Entity entity = serverWorld.getEntity(this.trackedEntityUuid);
        if (entity == null || !entity.isAlive()) return null;
        if (companion.squaredDistanceTo(entity) > ENTITY_SEARCH_RANGE_SQ) return null;
        return entity.getBlockPos().toImmutable();
    }

    /**
     * Build a GoalModel from SkillContext args.
     * Supports: target entity UUID, POI kind/label, escape source, follow player, exact position.
     */
    private GoalModel buildGoalModel(CompanionEntity companion, SkillContext ctx) {
        if (ctx == null) return null;
        JsonObject args = ctx.args();

        // GoalEntity: target entity by UUID
        if (ctx.hasTargetEntity()) {
            double followDist = args != null && args.has("follow_dist")
                ? args.get("follow_dist").getAsDouble() : 3.0;
            return new GoalModel.GoalEntity(ctx.targetEntityId(), followDist);
        }

        if (args != null) {
            // Entity target by name: {"target":"villager"} or {"entity":"pig"}
            String entityTarget = firstNonBlank(args, "target", "entity");
            if (entityTarget != null && !args.has("x") && !args.has("y") && !args.has("z")) {
                EntitySearchResult found = findNearbyEntity(companion, entityTarget);
                if (found != null) {
                    this.trackedEntityUuid = found.uuid;
                    this.trackedEntityName = entityTarget;
                    double followDist = args.has("follow_dist")
                        ? args.get("follow_dist").getAsDouble() : 3.0;
                    return new GoalModel.GoalEntity(found.uuid, followDist);
                }
            }

            // GoalEscape
            if (args.has("escape") || args.has("flee_from")) {
                String escapeKey = args.has("escape") ? "escape" : "flee_from";
                if (args.has("danger_x") && args.has("danger_y") && args.has("danger_z")) {
                    BlockPos danger = new BlockPos(
                        args.get("danger_x").getAsInt(),
                        args.get("danger_y").getAsInt(),
                        args.get("danger_z").getAsInt());
                    double minDist = args.has("min_distance") ? args.get("min_distance").getAsDouble() : 16.0;
                    return new GoalModel.GoalEscape(danger, minDist);
                }
            }

            // GoalFollow
            if (args.has("follow_player") && ctx.hasInitiator()) {
                double idealDist = args.has("ideal_distance") ? args.get("ideal_distance").getAsDouble() : 4.0;
                return new GoalModel.GoalFollow(ctx.initiatorPlayerId(), idealDist);
            }

            // GoalNear (explicit radius)
            if (args.has("radius") && args.has("x") && args.has("y") && args.has("z")) {
                BlockPos target = new BlockPos(
                    args.get("x").getAsInt(), args.get("y").getAsInt(), args.get("z").getAsInt());
                return new GoalModel.GoalNear(target, args.get("radius").getAsDouble());
            }

            // GoalPoi
            String poiKind = null;
            String poiLabel = null;
            if (args.has("poi")) {
                poiLabel = args.get("poi").getAsString();
                poiKind = args.has("poi_kind") ? args.get("poi_kind").getAsString() : "any";
                return new GoalModel.GoalPoi(poiKind, poiLabel);
            }
        }

        // Default: GoalPos for exact coordinate target
        if (ctx.hasTargetPos()) {
            return new GoalModel.GoalPos(ctx.targetPos());
        }
        if (this.requestedTarget != null && !(this.requestedTarget.getX() == 0 && this.requestedTarget.getZ() == 0)) {
            return new GoalModel.GoalPos(this.requestedTarget);
        }

        return null;
    }

    /**
     * Clamp the Y coordinate to the actual ground level at the given X/Z.
     * Searches downward from the requested Y (or world height) to find a standable position.
     * This prevents the companion from trying to navigate to a Y that's in the air or underground.
     */
    private BlockPos clampToGround(World world, BlockPos pos) {
        // If the position is already standable, use it as-is
        if (isStandable(world, pos)) {
            return pos;
        }
        // Search from the requested Y upward first (in case underground)
        for (int dy = 1; dy <= 10; dy++) {
            BlockPos up = pos.up(dy);
            if (isStandable(world, up)) {
                return up;
            }
        }
        // Search downward from the requested Y
        for (int dy = 1; dy <= 30; dy++) {
            BlockPos down = pos.down(dy);
            if (isStandable(world, down)) {
                return down;
            }
        }
        // If nothing found, search from a high Y down
        for (int y = 319; y > -64; y--) {
            BlockPos candidate = new BlockPos(pos.getX(), y, pos.getZ());
            if (isStandable(world, candidate)) {
                return candidate;
            }
        }
        return pos; // last resort, return original
    }

    private BlockPos resolveTargetFromContext(CompanionEntity companion, SkillContext ctx) {
        if (ctx == null) {
            return null;
        }
        if (ctx.targetPos() != null) {
            return ctx.targetPos().toImmutable();
        }
        JsonObject args = ctx.args();
        if (args == null) {
            return null;
        }
        if (args.has("x") && args.has("y") && args.has("z")) {
            return new BlockPos(
                args.get("x").getAsInt(),
                args.get("y").getAsInt(),
                args.get("z").getAsInt());
        }

        String named = firstNonBlank(args, "target", "destination", "waypoint", "poi", "location", "place", "entity");
        if (named != null) {
            // Try entity search first — "소 쪽으로 가봐" → entity:"cow"
            BlockPos entityPos = findNearbyEntityPos(companion, named);
            if (entityPos != null) {
                return entityPos;
            }
            BlockPos poiTarget = findNamedPoiTarget(companion, named);
            if (poiTarget != null) {
                return poiTarget;
            }
            GotoSkill waypoint = fromWaypoint(named, companion.getBlockPos());
            if (waypoint != null) {
                return waypoint.requestedTarget;
            }
        }
        return null;
    }

    private String firstNonBlank(JsonObject args, String... keys) {
        for (String key : keys) {
            if (!args.has(key)) {
                continue;
            }
            String value = args.get(key).getAsString();
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    /** Result of a nearby entity search: UUID + current position. */
    private record EntitySearchResult(UUID uuid, BlockPos pos) {}

    /**
     * Search for a nearby entity matching the given name and return its UUID and position.
     * Supports entity type IDs (cow, chicken, villager) and Korean names (소, 닭, 주민).
     */
    private EntitySearchResult findNearbyEntity(CompanionEntity companion, String entityName) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) return null;
        String lower = entityName.toLowerCase(java.util.Locale.ROOT).trim();
        String resolved = dev.aicompanion.mod.dialogue.RegistryLexicon.resolveEntity(lower);
        if (resolved.isEmpty()) resolved = lower;

        double closestDist = Double.MAX_VALUE;
        Entity closest = null;
        for (Entity entity : serverWorld.iterateEntities()) {
            if (entity == companion || entity == companion.getOwnerPlayer()) continue;
            if (!entity.isAlive()) continue;
            String entityId = net.minecraft.registry.Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
            if (entityId.equals(resolved) || entityId.contains(resolved) || resolved.contains(entityId)) {
                double dist = companion.squaredDistanceTo(entity);
                if (dist < closestDist && dist < ENTITY_SEARCH_RANGE_SQ) {
                    closestDist = dist;
                    closest = entity;
                }
            }
        }
        return closest != null ? new EntitySearchResult(closest.getUuid(), closest.getBlockPos().toImmutable()) : null;
    }

    /**
     * Legacy wrapper for resolveTargetFromContext compatibility.
     */
    private BlockPos findNearbyEntityPos(CompanionEntity companion, String entityName) {
        EntitySearchResult result = findNearbyEntity(companion, entityName);
        if (result != null) {
            // Also start tracking this entity for live position updates
            this.trackedEntityUuid = result.uuid;
            this.trackedEntityName = entityName;
        }
        return result != null ? result.pos : null;
    }

    private BlockPos findNamedPoiTarget(CompanionEntity companion, String targetName) {
        if (targetName == null || targetName.isBlank()) {
            return null;
        }
        String lower = targetName.toLowerCase(java.util.Locale.ROOT).trim();
        java.util.List<String> kinds = switch (lower) {
            case "home", "house", "집", "집안", "inside", "indoors", "기지", "은신처", "shelter" -> java.util.List.of("shelter", "container", "workstation");
            case "farm", "농장" -> java.util.List.of("farm", "farm_storage");
            case "portal", "포탈", "문" -> java.util.List.of("portal", "workstation");
            case "chest", "storage", "상자", "창고", "상자방" -> java.util.List.of("container");
            case "bed", "침대" -> java.util.List.of("shelter");
            case "village", "마을" -> java.util.List.of("village");
            default -> java.util.List.of();
        };

        // Search by kind mapping first
        for (String kind : kinds) {
            try {
                var poi = companion.getMemorySystem().findNearestPointOfInterest(kind, companion.getBlockPos(), 192.0D);
                if (poi.isPresent()) {
                    return poi.get().position().toImmutable();
                }
            } catch (Exception ignored) {
                AiCompanionMod.LOGGER.debug("[GotoSkill] Swallowed exception", ignored);
            }
        }

        // Fallback: search all POIs by label match (supports user-registered custom labels)
        try {
            var allPois = companion.getMemorySystem().snapshotPointsOfInterest();
            BlockPos best = null;
            double bestDist = Double.MAX_VALUE;
            for (var poi : allPois) {
                String poiLabel = poi.label().toLowerCase(java.util.Locale.ROOT);
                String poiKind = poi.kind().toLowerCase(java.util.Locale.ROOT);
                if (poiLabel.contains(lower) || lower.contains(poiLabel)
                        || poiKind.contains(lower) || lower.contains(poiKind)) {
                    double dist = poi.position().getSquaredDistance(companion.getBlockPos());
                    if (dist < bestDist) {
                        bestDist = dist;
                        best = poi.position().toImmutable();
                    }
                }
            }
            if (best != null) {
                return best;
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[GotoSkill] Swallowed exception", ignored);
        }

        // Also try the static PointOfInterestMemory registry
        Optional<PointOfInterestMemory.PoiMatch> staticMatch =
            PointOfInterestMemory.findNearestPoi(companion.getBlockPos(), lower);
        if (staticMatch.isPresent()) {
            return staticMatch.get().position().toImmutable();
        }

        return null;
    }

    private BlockPos resolveNavigationTarget(World world, BlockPos targetPos) {
        if (this.navigationTarget != null && this.resolvedTarget != null && this.resolvedTarget.equals(targetPos)) {
            return this.navigationTarget;
        }
        this.navigationTarget = findApproachTarget(world, targetPos);
        return this.navigationTarget;
    }

    private BlockPos findApproachTarget(World world, BlockPos targetPos) {
        if (isStandable(world, targetPos)) {
            return targetPos.toImmutable();
        }

        BlockPos best = null;
        double bestScore = Double.MAX_VALUE;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos candidate = targetPos.add(dx, dy, dz);
                    if (!isStandable(world, candidate)) {
                        continue;
                    }
                    double score = candidate.getSquaredDistance(targetPos);
                    if (score < bestScore) {
                        best = candidate.toImmutable();
                        bestScore = score;
                    }
                }
            }
        }
        return best != null ? best : targetPos.toImmutable();
    }

    private boolean isStandable(World world, BlockPos pos) {
        BlockState feet = world.getBlockState(pos);
        BlockState head = world.getBlockState(pos.up());
        BlockState ground = world.getBlockState(pos.down());
        return !feet.blocksMovement()
            && !head.blocksMovement()
            && (ground.blocksMovement() || ground.getBlock() instanceof LadderBlock);
    }

    private boolean hasArrived(CompanionEntity companion, BlockPos navTarget) {
        return horizontalDistanceSq(companion, navTarget) <= ARRIVAL_HORIZONTAL_DISTANCE_SQ
            && Math.abs(companion.getY() - navTarget.getY()) <= ARRIVAL_VERTICAL_DELTA;
    }

    private double horizontalDistanceSq(CompanionEntity companion, BlockPos pos) {
        double dx = companion.getX() - (pos.getX() + 0.5);
        double dz = companion.getZ() - (pos.getZ() + 0.5);
        return dx * dx + dz * dz;
    }

    private void tickLadder(CompanionEntity companion, BlockPos targetPos) {
        BlockState feetState = companion.getWorld().getBlockState(companion.getBlockPos());
        if (!(feetState.getBlock() instanceof LadderBlock)) {
            return;
        }
        boolean climbUp = targetPos.getY() > companion.getY();
        double yVel = climbUp ? LADDER_CLIMB_SPEED : -LADDER_CLIMB_SPEED;
        companion.setVelocity(
            companion.getVelocity().x * 0.2,
            yVel,
            companion.getVelocity().z * 0.2);
    }

    /**
     * When the companion is in water, apply swim velocity to prevent sinking
     * and help reach underwater or cross-water targets.
     * If the target is above water surface, swim upward. If below, swim down.
     * Otherwise maintain surface level.
     */
    private void tickSwim(CompanionEntity companion, BlockPos targetPos) {
        if (!companion.isTouchingWater()) {
            return;
        }
        boolean targetAbove = targetPos.getY() > companion.getY() + 1.0;
        boolean targetBelow = targetPos.getY() < companion.getY() - 2.0;
        boolean submerged = companion.isSubmergedInWater();

        double yVel;
        if (targetAbove || (!targetBelow && submerged)) {
            // Swim upward toward surface or toward a target above
            yVel = SWIM_SPEED;
            companion.setSwimming(true);
        } else if (targetBelow) {
            // Dive down toward underwater target
            yVel = -SWIM_SPEED * 0.5;
        } else {
            // Maintain at surface
            yVel = companion.getVelocity().y < -0.03 ? SWIM_SPEED * 0.5 : 0.0;
        }

        if (yVel != 0.0) {
            companion.setVelocity(
                companion.getVelocity().x,
                companion.getVelocity().y + yVel,
                companion.getVelocity().z
            );
        }

        // Low air warning: force surface if air is critical
        if (companion.getMaxAir() > 0 && companion.getAir() <= Math.round(companion.getMaxAir() * SWIM_SURFACE_THRESHOLD)) {
            companion.setVelocity(
                companion.getVelocity().x * 0.5,
                SWIM_SPEED * 2.0,
                companion.getVelocity().z * 0.5
            );
        }
    }

    private void tickDoorDetection(CompanionEntity companion) {
        BlockPos pos = companion.getBlockPos();
        World world = companion.getWorld();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos check = pos.add(dx, 0, dz);
                BlockState state = world.getBlockState(check);
                if (state.getBlock() instanceof DoorBlock) {
                    double d = companion.getPos().squaredDistanceTo(
                        check.getX() + 0.5, check.getY(), check.getZ() + 0.5);
                    if (d < 4.0 && !isIronDoor(state) && !isDoorOpen(state)) {
                        openDoor(world, check, state);
                    }
                } else if (state.getBlock() instanceof FenceGateBlock) {
                    double d = companion.getPos().squaredDistanceTo(
                        check.getX() + 0.5, check.getY(), check.getZ() + 0.5);
                    if (d < 4.0) {
                        try {
                            boolean open = state.get(FenceGateBlock.OPEN);
                            if (!open) {
                                world.setBlockState(check, state.with(FenceGateBlock.OPEN, true));
                                this.openedDoorPos = check;
                                this.doorCloseCountdown = DOOR_CLOSE_DELAY;
                            }
                        } catch (Exception ignored) {
                            AiCompanionMod.LOGGER.debug("[GotoSkill] Swallowed exception", ignored);
                        }
                    }
                }
            }
        }
    }

    private boolean isIronDoor(BlockState state) {
        return state.getBlock().getTranslationKey().contains("iron");
    }

    private boolean isDoorOpen(BlockState state) {
        try {
            return state.get(DoorBlock.OPEN);
        } catch (Exception e) {
            return false;
        }
    }

    private void openDoor(World world, BlockPos pos, BlockState state) {
        try {
            world.setBlockState(pos, state.with(DoorBlock.OPEN, true));
            BlockPos other = state.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos.up() : pos.down();
            BlockState otherState = world.getBlockState(other);
            if (otherState.getBlock() instanceof DoorBlock) {
                world.setBlockState(other, otherState.with(DoorBlock.OPEN, true));
            }
            this.openedDoorPos = pos;
            this.doorCloseCountdown = DOOR_CLOSE_DELAY;
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[GotoSkill] Swallowed exception", ignored);
        }
    }

    private void tickDoorClose(World world) {
        if (this.openedDoorPos == null) {
            return;
        }
        this.doorCloseCountdown--;
        if (this.doorCloseCountdown <= 0) {
            closeDoor(world, this.openedDoorPos);
            this.openedDoorPos = null;
        }
    }

    private void closeDoor(World world, BlockPos pos) {
        try {
            BlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof DoorBlock && isDoorOpen(state)) {
                world.setBlockState(pos, state.with(DoorBlock.OPEN, false));
                BlockPos other = state.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos.up() : pos.down();
                BlockState otherState = world.getBlockState(other);
                if (otherState.getBlock() instanceof DoorBlock) {
                    world.setBlockState(other, otherState.with(DoorBlock.OPEN, false));
                }
            } else if (state.getBlock() instanceof FenceGateBlock) {
                world.setBlockState(pos, state.with(FenceGateBlock.OPEN, false));
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[GotoSkill] Swallowed exception", ignored);
        }
    }

    private boolean tryBreakObstacleToward(CompanionEntity companion, BlockPos targetPos) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return false;
        }
        Vec3d offset = new Vec3d(
            targetPos.getX() + 0.5 - companion.getX(),
            0.0,
            targetPos.getZ() + 0.5 - companion.getZ());
        if (offset.lengthSquared() < 0.25) {
            return false;
        }
        Vec3d normalized = offset.normalize();
        BlockPos feetPos = BlockPos.ofFloored(
            companion.getX() + normalized.x * 0.9,
            companion.getY(),
            companion.getZ() + normalized.z * 0.9);
        if (tryBreakBlock(companion, serverWorld, feetPos)) {
            return true;
        }
        return tryBreakBlock(companion, serverWorld, feetPos.up());
    }

    private boolean tryBreakBlock(CompanionEntity companion, ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.isAir() || !state.blocksMovement() || !state.getFluidState().isEmpty() || state.isOf(Blocks.BEDROCK)) {
            return false;
        }
        // If it's a door or fence gate, open it instead of breaking it
        if (state.getBlock() instanceof DoorBlock) {
            if (!isIronDoor(state) && !isDoorOpen(state)) {
                openDoor(world, pos, state);
                return true;
            }
            return false; // iron door or already open — don't break
        }
        if (state.getBlock() instanceof FenceGateBlock) {
            try {
                if (!state.get(FenceGateBlock.OPEN)) {
                    world.setBlockState(pos, state.with(FenceGateBlock.OPEN, true));
                    this.openedDoorPos = pos;
                    this.doorCloseCountdown = DOOR_CLOSE_DELAY;
                    return true;
                }
            } catch (Exception ignored) {
                AiCompanionMod.LOGGER.debug("[GotoSkill] Swallowed exception", ignored);
            }
            return false;
        }
        companion.swingHand(Hand.MAIN_HAND);
        return world.breakBlock(pos, false, companion);
    }

    private boolean sweepToWalkable(CompanionEntity companion) {
        BlockPos center = companion.getBlockPos();
        World world = companion.getWorld();
        for (BlockPos candidate : BlockPos.iterate(center.add(-3, -1, -3), center.add(3, 1, 3))) {
            if (isStandable(world, candidate)) {
                startNavigation(companion, candidate.toImmutable(), 1.16);
                return true;
            }
        }
        return false;
    }
}
