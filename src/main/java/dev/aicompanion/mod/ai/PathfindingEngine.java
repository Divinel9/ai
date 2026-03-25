package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.LadderBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.LightType;
import net.minecraft.world.World;

public final class PathfindingEngine {
    private static final int ASYNC_MAX_NODE_EXPANSIONS = 1024;
    private static final int MAX_NODE_EXPANSIONS = 2048;
    private static final int MAX_HORIZONTAL_SEARCH_RADIUS = 48;
    private static final int MAX_VERTICAL_SEARCH_RADIUS = 16;
    private static final int MAX_FALL_DEPTH = 4;
    private static final long REPATH_COOLDOWN_TICKS = 20L;
    private static final long STUCK_REPATH_TICKS = 30L;
    private static final long EXECUTION_TIMEOUT_TICKS = 240L;
    private static final double WAYPOINT_REACH_DISTANCE_SQ = 2.25D;
    private static final double HEURISTIC_VERTICAL_WEIGHT = 1.6D;
    private static final double HEURISTIC_DIAGONAL_WEIGHT = 0.2D;
    private static final double DANGER_COST_STRONG = 12.0D;
    private static final double DANGER_COST_MEDIUM = 6.0D;
    private static final double DANGER_COST_LIGHT = 2.0D;
    private static final double HOSTILE_ENTITY_COST = 8.0D;
    private static final int RECENT_STATS_LIMIT = 8;

    private static final ExecutorService ASYNC_EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "companion-pathfinder");
        thread.setDaemon(true);
        return thread;
    });

    private final Map<UUID, ExecutionState> activeExecutions = new HashMap<>();
    private final Deque<PathStats> recentStats = new ArrayDeque<>();

    /**
     * Plan a path asynchronously on a daemon thread.
     * Takes a snapshot of the world block state to avoid ConcurrentModificationException.
     * Uses a reduced node budget ({@link #ASYNC_MAX_NODE_EXPANSIONS}) for responsiveness.
     *
     * @return a future containing the list of waypoints (empty list if unreachable)
     */
    public CompletableFuture<List<PathNode>> planPathAsync(CompanionEntity companion, NavigationRequest request) {
        if (companion == null || request == null || request.target() == null || companion.getWorld() == null) {
            return CompletableFuture.completedFuture(List.of());
        }

        // Snapshot immutable data on the main thread before going async
        BlockPos startPos = companion.getBlockPos().toImmutable();
        BlockPos goalPos = request.target().toImmutable();
        World world = companion.getWorld();

        // Snapshot all block states in the search area on the main thread
        int minX = Math.min(startPos.getX(), goalPos.getX()) - MAX_HORIZONTAL_SEARCH_RADIUS;
        int maxX = Math.max(startPos.getX(), goalPos.getX()) + MAX_HORIZONTAL_SEARCH_RADIUS;
        int minZ = Math.min(startPos.getZ(), goalPos.getZ()) - MAX_HORIZONTAL_SEARCH_RADIUS;
        int maxZ = Math.max(startPos.getZ(), goalPos.getZ()) + MAX_HORIZONTAL_SEARCH_RADIUS;
        int minY = Math.min(startPos.getY(), goalPos.getY()) - MAX_VERTICAL_SEARCH_RADIUS;
        int maxY = Math.max(startPos.getY(), goalPos.getY()) + MAX_VERTICAL_SEARCH_RADIUS;

        // Build a lightweight block state snapshot (HashMap of immutable positions)
        Map<Long, BlockState> blockSnapshot = new HashMap<>();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int y = minY; y <= maxY; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    blockSnapshot.put(pos.asLong(), world.getBlockState(pos));
                }
            }
        }

        // Build snapshot of hostile entity positions (for hazard avoidance)
        List<BlockPos> hostilePositions;
        if (request.avoidHostiles()) {
            Box searchBox = new Box(minX, minY, minZ, maxX + 1, maxY + 1, maxZ + 1);
            hostilePositions = world.getOtherEntities(companion, searchBox,
                    entity -> entity instanceof HostileEntity && entity.isAlive())
                .stream()
                .map(entity -> entity.getBlockPos().toImmutable())
                .toList();
        } else {
            hostilePositions = List.of();
        }

        boolean isNight = world.isNight();

        return CompletableFuture.supplyAsync(() ->
            planPathFromSnapshot(
                startPos, goalPos, request, blockSnapshot,
                hostilePositions, isNight, ASYNC_MAX_NODE_EXPANSIONS
            ), ASYNC_EXECUTOR);
    }

    /**
     * Pure A* search that reads only from the snapshot — no World access.
     */
    private List<PathNode> planPathFromSnapshot(
            BlockPos start,
            BlockPos goalRaw,
            NavigationRequest request,
            Map<Long, BlockState> blocks,
            List<BlockPos> hostilePositions,
            boolean isNight,
            int maxExpansions
    ) {
        BlockPos goal = normalizeGoalSnapshot(blocks, goalRaw);
        PriorityQueue<SearchNode> open = new PriorityQueue<>(Comparator.comparingDouble(SearchNode::fScore));
        Map<BlockPos, SearchNode> best = new HashMap<>();
        Set<BlockPos> closed = new HashSet<>();

        SearchNode startNode = new SearchNode(start, 0.0D, heuristicForTest(start, goal), null, NodeAction.WALK, null, 0.0D);
        open.add(startNode);
        best.put(start, startNode);
        int expansions = 0;

        while (!open.isEmpty() && expansions < maxExpansions) {
            SearchNode current = open.poll();
            if (!closed.add(current.pos())) {
                continue;
            }
            if (isGoalReached(current.pos(), goal)) {
                return buildNodeList(current);
            }
            expansions++;
            for (SearchNode neighbor : neighborsFromSnapshot(current, start, goal, request, blocks, hostilePositions, isNight)) {
                SearchNode known = best.get(neighbor.pos());
                if (known != null && known.gScore() <= neighbor.gScore()) {
                    continue;
                }
                best.put(neighbor.pos(), neighbor);
                open.add(neighbor);
            }
        }
        return List.of();
    }

    private List<PathNode> buildNodeList(SearchNode terminalNode) {
        ArrayList<PathNode> reversed = new ArrayList<>();
        SearchNode cursor = terminalNode;
        while (cursor != null) {
            reversed.add(new PathNode(cursor.pos(), cursor.action(), cursor.operationPos()));
            cursor = cursor.parent();
        }
        ArrayList<PathNode> nodes = new ArrayList<>(reversed.size());
        for (int index = reversed.size() - 1; index >= 0; index--) {
            nodes.add(reversed.get(index));
        }
        return List.copyOf(nodes);
    }

    private List<SearchNode> neighborsFromSnapshot(
            SearchNode current, BlockPos origin, BlockPos goal, NavigationRequest request,
            Map<Long, BlockState> blocks, List<BlockPos> hostilePositions, boolean isNight
    ) {
        ArrayList<SearchNode> neighbors = new ArrayList<>();
        for (Direction direction : Direction.Type.HORIZONTAL) {
            BlockPos next = current.pos().offset(direction);
            if (!withinSearchBounds(origin, goal, next)) {
                continue;
            }
            // Walk
            if (isOccupiableSnapshot(blocks, next) && hasSupportSnapshot(blocks, next.down())) {
                double hazard = hazardCostSnapshot(blocks, next, request, hostilePositions, isNight);
                neighbors.add(new SearchNode(next.toImmutable(), current.gScore() + 1.0D + hazard,
                        heuristicForTest(next, goal), current, NodeAction.WALK, null, hazard));
            } else {
                // Door / gate
                BlockState feetState = snapshotState(blocks, next);
                if (feetState != null && (feetState.getBlock() instanceof DoorBlock
                        || feetState.getBlock() instanceof FenceGateBlock
                        || feetState.getBlock() instanceof TrapdoorBlock)) {
                    if (hasSupportSnapshot(blocks, next.down())) {
                        NodeAction action = feetState.getBlock() instanceof DoorBlock ? NodeAction.OPEN_DOOR
                                : feetState.getBlock() instanceof FenceGateBlock ? NodeAction.OPEN_GATE
                                : NodeAction.OPEN_TRAPDOOR;
                        neighbors.add(new SearchNode(next.toImmutable(), current.gScore() + 1.2D,
                                heuristicForTest(next, goal), current, action, next.toImmutable(), 0.0D));
                    }
                }
            }
            // Jump
            BlockPos jumpPos = next.up();
            if (isOccupiableSnapshot(blocks, jumpPos) && isOccupiableSnapshot(blocks, jumpPos.up())
                    && hasSupportSnapshot(blocks, jumpPos.down())) {
                BlockState nextState = snapshotState(blocks, next);
                if (nextState != null && nextState.blocksMovement()) {
                    double hazard = hazardCostSnapshot(blocks, jumpPos, request, hostilePositions, isNight);
                    neighbors.add(new SearchNode(jumpPos.toImmutable(), current.gScore() + 1.8D + hazard,
                            heuristicForTest(jumpPos, goal), current, NodeAction.JUMP, null, hazard));
                }
            }
            // Fall
            if (isOccupiableSnapshot(blocks, next) && !hasSupportSnapshot(blocks, next.down())) {
                for (int depth = 1; depth <= MAX_FALL_DEPTH; depth++) {
                    BlockPos landing = next.down(depth);
                    if (isOccupiableSnapshot(blocks, landing) && isOccupiableSnapshot(blocks, landing.up())
                            && hasSupportSnapshot(blocks, landing.down())) {
                        double hazard = hazardCostSnapshot(blocks, landing, request, hostilePositions, isNight)
                                + Math.max(0.0D, depth - 1) * 0.8D;
                        neighbors.add(new SearchNode(landing.toImmutable(), current.gScore() + 1.4D + depth + hazard,
                                heuristicForTest(landing, goal), current, NodeAction.FALL, null, hazard));
                        break;
                    }
                }
            }
        }
        // Climb
        BlockState feetState = snapshotState(blocks, current.pos());
        BlockState belowState = snapshotState(blocks, current.pos().down());
        if ((feetState != null && isClimbableState(feetState)) || (belowState != null && isClimbableState(belowState))) {
            for (Direction dir : List.of(Direction.UP, Direction.DOWN)) {
                BlockPos target = current.pos().offset(dir);
                if (withinSearchBounds(origin, goal, target) && isOccupiableSnapshot(blocks, target)) {
                    double hazard = hazardCostSnapshot(blocks, target, request, hostilePositions, isNight);
                    neighbors.add(new SearchNode(target.toImmutable(), current.gScore() + 1.8D + hazard,
                            heuristicForTest(target, goal), current, NodeAction.CLIMB, null, hazard));
                }
            }
        }
        // Swim
        if (feetState != null && isWaterState(feetState)) {
            for (Direction dir : Direction.values()) {
                BlockPos target = current.pos().offset(dir);
                if (!withinSearchBounds(origin, goal, target)) continue;
                BlockState tState = snapshotState(blocks, target);
                if (isOccupiableSnapshot(blocks, target) || (tState != null && isWaterState(tState))) {
                    double hazard = hazardCostSnapshot(blocks, target, request, hostilePositions, isNight);
                    neighbors.add(new SearchNode(target.toImmutable(), current.gScore() + 2.2D + hazard,
                            heuristicForTest(target, goal), current, NodeAction.SWIM, null, hazard));
                }
            }
        }
        return neighbors;
    }

    private BlockState snapshotState(Map<Long, BlockState> blocks, BlockPos pos) {
        return blocks.get(pos.asLong());
    }

    private boolean isOccupiableSnapshot(Map<Long, BlockState> blocks, BlockPos pos) {
        BlockState state = blocks.get(pos.asLong());
        if (state == null) return false;
        if (state.isAir()) return true;
        Block block = state.getBlock();
        if (block instanceof DoorBlock) {
            try { return state.get(DoorBlock.OPEN); } catch (Exception e) { return false; }
        }
        if (block instanceof FenceGateBlock) {
            try { return state.get(FenceGateBlock.OPEN); } catch (Exception e) { return false; }
        }
        if (block instanceof TrapdoorBlock) {
            try { return state.get(TrapdoorBlock.OPEN); } catch (Exception e) { return false; }
        }
        return !state.blocksMovement()
                || state.isOf(Blocks.WATER)
                || state.isOf(Blocks.COBWEB)
                || state.isOf(Blocks.VINE)
                || block instanceof LadderBlock;
    }

    private boolean hasSupportSnapshot(Map<Long, BlockState> blocks, BlockPos pos) {
        BlockState state = blocks.get(pos.asLong());
        if (state == null) return false;
        return state.blocksMovement()
                || state.isOf(Blocks.WATER)
                || state.isOf(Blocks.LADDER)
                || state.isOf(Blocks.VINE);
    }

    private boolean isClimbableState(BlockState state) {
        return state.isOf(Blocks.LADDER) || state.isOf(Blocks.VINE) || state.getBlock() instanceof LadderBlock;
    }

    private boolean isWaterState(BlockState state) {
        return state.isOf(Blocks.WATER) || (!state.getFluidState().isEmpty() && state.getFluidState().isStill());
    }

    private BlockPos normalizeGoalSnapshot(Map<Long, BlockState> blocks, BlockPos target) {
        if (hasSupportSnapshot(blocks, target.down())
                && isOccupiableSnapshot(blocks, target)
                && isOccupiableSnapshot(blocks, target.up())) {
            return target.toImmutable();
        }
        for (int offset = 1; offset <= 2; offset++) {
            BlockPos lowered = target.down(offset);
            if (hasSupportSnapshot(blocks, lowered.down())
                    && isOccupiableSnapshot(blocks, lowered)
                    && isOccupiableSnapshot(blocks, lowered.up())) {
                return lowered.toImmutable();
            }
        }
        for (int offset = 1; offset <= 2; offset++) {
            BlockPos raised = target.up(offset);
            if (hasSupportSnapshot(blocks, raised.down())
                    && isOccupiableSnapshot(blocks, raised)
                    && isOccupiableSnapshot(blocks, raised.up())) {
                return raised.toImmutable();
            }
        }
        return target.toImmutable();
    }

    private double hazardCostSnapshot(
            Map<Long, BlockState> blocks, BlockPos pos, NavigationRequest request,
            List<BlockPos> hostilePositions, boolean isNight
    ) {
        double cost = 0.0D;
        BlockState feet = snapshotState(blocks, pos);
        BlockState below = snapshotState(blocks, pos.down());
        if (feet != null && isSevereDanger(feet) || below != null && isSevereDanger(below)) {
            cost += request.preferSafePath() ? DANGER_COST_STRONG : DANGER_COST_MEDIUM;
        }
        if (feet != null && isModerateDanger(feet) || below != null && isModerateDanger(below)) {
            cost += DANGER_COST_MEDIUM;
        }
        if (feet != null && isLightDanger(feet) || below != null && isLightDanger(below)) {
            cost += DANGER_COST_LIGHT;
        }
        if (request.avoidHostiles()) {
            long nearbyCount = hostilePositions.stream()
                    .filter(hp -> hp.getSquaredDistance(pos) <= 9.0D)
                    .count();
            cost += nearbyCount * HOSTILE_ENTITY_COST;
        }
        // Cliff avoidance (from CliffHesitation): penalize positions with large drops ahead
        if (request.preferSafePath()) {
            int cliffDrop = measureCliffDropSnapshot(blocks, pos);
            if (cliffDrop >= 4) {
                cost += DANGER_COST_STRONG;
            } else if (cliffDrop >= 3) {
                cost += DANGER_COST_MEDIUM;
            }
        }
        // Danger corridor avoidance (from DangerCorridorMapper): penalize narrow passages near hazards
        if (request.preferSafePath() && isDangerCorridorSnapshot(blocks, pos)) {
            cost += DANGER_COST_MEDIUM;
        }
        if (request.playerCommandPriority()) {
            cost *= 0.85D;
        }
        return cost;
    }

    /**
     * Measure cliff drop at a position (from CliffHesitation logic).
     * Returns the number of consecutive air blocks below, 0 if solid ground.
     */
    private int measureCliffDropSnapshot(Map<Long, BlockState> blocks, BlockPos pos) {
        for (int depth = 1; depth <= MAX_FALL_DEPTH + 2; depth++) {
            BlockState state = snapshotState(blocks, pos.down(depth));
            if (state != null && state.blocksMovement()) {
                return depth - 1;
            }
        }
        return MAX_FALL_DEPTH + 2;
    }

    /**
     * Check if position is in a danger corridor (from DangerCorridorMapper).
     * A danger corridor is a narrow walkable passage (width <= 2) adjacent to hazards.
     */
    private boolean isDangerCorridorSnapshot(Map<Long, BlockState> blocks, BlockPos pos) {
        BlockState state = snapshotState(blocks, pos);
        if (state == null || !state.isAir()) return false;
        BlockState belowState = snapshotState(blocks, pos.down());
        if (belowState == null || !belowState.blocksMovement()) return false;

        // Check if any adjacent block is a hazard
        boolean hazardNearby = false;
        for (Direction dir : Direction.values()) {
            BlockState adjacent = snapshotState(blocks, pos.offset(dir));
            if (adjacent != null && isSevereDanger(adjacent)) {
                hazardNearby = true;
                break;
            }
        }
        if (!hazardNearby) return false;

        // Check corridor width (narrow passage = danger corridor)
        int widthX = 1;
        for (Direction dir : List.of(Direction.EAST, Direction.WEST)) {
            BlockPos check = pos.offset(dir);
            BlockState checkState = snapshotState(blocks, check);
            if (checkState != null && checkState.isAir()) widthX++;
        }
        int widthZ = 1;
        for (Direction dir : List.of(Direction.NORTH, Direction.SOUTH)) {
            BlockPos check = pos.offset(dir);
            BlockState checkState = snapshotState(blocks, check);
            if (checkState != null && checkState.isAir()) widthZ++;
        }
        return widthX <= 2 || widthZ <= 2;
    }

    public boolean start(CompanionEntity companion, BlockPos target, double speed, String reason) {
        return start(companion, NavigationRequest.basic(target, speed, reason));
    }

    public boolean start(CompanionEntity companion, NavigationRequest request) {
        if (companion == null || request == null || request.target() == null || companion.getWorld() == null) {
            return false;
        }
        Optional<PathPlan> plan = planPath(companion, request);
        if (plan.isEmpty()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("path:failed:reason=unreachable:target=" + pos(request.target()));
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, "path:failed:reason=unreachable:target=" + pos(request.target()));
            return false;
        }
        PathPlan resolvedPlan = plan.get();
        long tick = companion.getWorld().getTime();
        BlockPos progressPos = companion.getBlockPos().toImmutable();
        ExecutionState state = new ExecutionState(
            resolvedPlan,
            request,
            Math.min(1, Math.max(0, resolvedPlan.nodes().size() - 1)),
            progressPos,
            tick,
            tick,
            tick,
            0,
            ExecutionStatus.RUNNING
        );
        this.activeExecutions.put(companion.getUuid(), state);
        issueCurrentWaypoint(companion, state);
        companion.getBehaviorSettings().setLastWorkCycleSummary(
            "path:started:target=" + pos(request.target())
                + ":waypoints=" + resolvedPlan.nodes().size()
                + ":cost=" + formatCost(resolvedPlan.totalCost())
        );
        rememberStats(resolvedPlan.stats());
        return true;
    }

    public ExecutionStatus tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return ExecutionStatus.IDLE;
        }
        ExecutionState state = this.activeExecutions.get(companion.getUuid());
        if (state == null) {
            return ExecutionStatus.IDLE;
        }
        long tick = companion.getWorld().getTime();
        if (tick - state.startedAtTick() >= EXECUTION_TIMEOUT_TICKS) {
            fail(companion, "timeout", state.request().target());
            return ExecutionStatus.FAILED;
        }
        if (companion.squaredDistanceTo(state.lastProgressPos().getX() + 0.5D, state.lastProgressPos().getY(), state.lastProgressPos().getZ() + 0.5D) > 1.0D) {
            state = state.withProgress(companion.getBlockPos().toImmutable(), tick);
            this.activeExecutions.put(companion.getUuid(), state);
        }
        if (state.currentIndex() >= state.plan().nodes().size()) {
            complete(companion, state);
            return ExecutionStatus.COMPLETED;
        }
        PathNode node = state.plan().nodes().get(state.currentIndex());
        if (isReached(companion, node.pos())) {
            int nextIndex = state.currentIndex() + 1;
            if (nextIndex >= state.plan().nodes().size()) {
                complete(companion, state.withIndex(nextIndex));
                return ExecutionStatus.COMPLETED;
            }
            state = state.withIndex(nextIndex).withProgress(companion.getBlockPos().toImmutable(), tick);
            this.activeExecutions.put(companion.getUuid(), state);
            node = state.plan().nodes().get(state.currentIndex());
        }
        if (!prepareWaypoint(companion, node, state.request().speed())) {
            fail(companion, "blocked", state.request().target());
            return ExecutionStatus.FAILED;
        }
        if (tick - state.lastProgressTick() >= STUCK_REPATH_TICKS && tick - state.lastRepathTick() >= REPATH_COOLDOWN_TICKS) {
            Optional<PathPlan> replanned = planPath(companion, state.request());
            if (replanned.isPresent()) {
                PathPlan newPlan = replanned.get();
                state = new ExecutionState(
                    newPlan,
                    state.request(),
                    Math.min(1, Math.max(0, newPlan.nodes().size() - 1)),
                    companion.getBlockPos().toImmutable(),
                    state.startedAtTick(),
                    tick,
                    tick,
                    state.failureCount(),
                    ExecutionStatus.RUNNING
                );
                this.activeExecutions.put(companion.getUuid(), state);
                issueCurrentWaypoint(companion, state);
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "path:replanned:target=" + pos(state.request().target())
                        + ":cost=" + formatCost(newPlan.totalCost())
                );
                rememberStats(newPlan.stats());
                return ExecutionStatus.REPLANNING;
            }
            int nextFailureCount = state.failureCount() + 1;
            if (nextFailureCount >= 2) {
                fail(companion, "stuck", state.request().target());
                return ExecutionStatus.FAILED;
            }
            state = state.withRepathTick(tick).withFailureCount(nextFailureCount);
            this.activeExecutions.put(companion.getUuid(), state);
        }
        issueCurrentWaypoint(companion, state);
        return ExecutionStatus.RUNNING;
    }

    public void interruptForPlayerCommand(CompanionEntity companion, String reason) {
        if (companion == null) {
            return;
        }
        if (this.activeExecutions.remove(companion.getUuid()) == null) {
            return;
        }
        companion.getNavigation().stop();
        companion.getBehaviorSettings().setLastWorkCycleSummary("path:interrupted:reason=" + sanitize(reason));
    }

    public String runtimeStatusCode(CompanionEntity companion) {
        if (companion == null) {
            return "path:idle";
        }
        ExecutionState state = this.activeExecutions.get(companion.getUuid());
        if (state == null) {
            return "path:idle";
        }
        return "path:" + state.status().name().toLowerCase(Locale.ROOT)
            + ":target=" + pos(state.request().target())
            + ":index=" + state.currentIndex()
            + ":size=" + state.plan().nodes().size()
            + ":cost=" + formatCost(state.plan().totalCost());
    }

    public Optional<ExecutionState> executionState(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(this.activeExecutions.get(companion.getUuid()));
    }

    public List<String> recentPathStats() {
        return this.recentStats.stream()
            .map(stats -> "path:stats:nodes=" + stats.nodeCount()
                + ":expanded=" + stats.expandedNodes()
                + ":hazard=" + formatCost(stats.hazardCost())
                + ":break=" + stats.breakActions()
                + ":door=" + stats.doorActions())
            .toList();
    }

    public static double heuristicForTest(BlockPos start, BlockPos target) {
        double dx = Math.abs(start.getX() - target.getX());
        double dy = Math.abs(start.getY() - target.getY());
        double dz = Math.abs(start.getZ() - target.getZ());
        return dx + dz + (dy * HEURISTIC_VERTICAL_WEIGHT) + (Math.min(dx, dz) * HEURISTIC_DIAGONAL_WEIGHT);
    }

    static boolean isGoalReachedForTest(BlockPos current, BlockPos goal) {
        return current != null && goal != null && current.getManhattanDistance(goal) <= 1;
    }

    private Optional<PathPlan> planPath(CompanionEntity companion, NavigationRequest request) {
        World world = companion.getWorld();
        BlockPos start = companion.getBlockPos().toImmutable();
        BlockPos goal = normalizeGoal(world, request.target());
        PriorityQueue<SearchNode> open = new PriorityQueue<>(Comparator.comparingDouble(SearchNode::fScore));
        Map<BlockPos, SearchNode> best = new HashMap<>();
        Set<BlockPos> closed = new HashSet<>();
        SearchNode startNode = new SearchNode(start, 0.0D, heuristicForTest(start, goal), null, NodeAction.WALK, null, 0.0D);
        open.add(startNode);
        best.put(start, startNode);
        int expansions = 0;

        while (!open.isEmpty() && expansions < MAX_NODE_EXPANSIONS) {
            SearchNode current = open.poll();
            if (!closed.add(current.pos())) {
                continue;
            }
            if (isGoalReached(current.pos(), goal)) {
                PathPlan plan = buildPlan(current, expansions);
                return Optional.of(plan);
            }
            expansions++;
            for (SearchNode neighbor : neighbors(companion, current, goal, request)) {
                SearchNode known = best.get(neighbor.pos());
                if (known != null && known.gScore() <= neighbor.gScore()) {
                    continue;
                }
                best.put(neighbor.pos(), neighbor);
                open.add(neighbor);
            }
        }
        return Optional.empty();
    }

    private Iterable<SearchNode> neighbors(CompanionEntity companion, SearchNode current, BlockPos goal, NavigationRequest request) {
        ArrayList<SearchNode> neighbors = new ArrayList<>();
        for (Direction direction : Direction.Type.HORIZONTAL) {
            appendDirectionalNeighbors(companion, current, goal, request, direction, neighbors);
        }
        appendClimbNeighbors(companion, current, goal, request, neighbors);
        appendSwimNeighbors(companion, current, goal, request, neighbors);
        return neighbors;
    }

    private void appendDirectionalNeighbors(
        CompanionEntity companion,
        SearchNode current,
        BlockPos goal,
        NavigationRequest request,
        Direction direction,
        List<SearchNode> neighbors
    ) {
        BlockPos next = current.pos().offset(direction);
        if (!withinSearchBounds(companion.getBlockPos(), goal, next)) {
            return;
        }
        NeighborCandidate walk = walkCandidate(companion, next, direction, request);
        if (walk != null) {
            neighbors.add(toSearchNode(current, goal, walk));
        }
        NeighborCandidate jump = jumpCandidate(companion, current.pos(), next, direction, request);
        if (jump != null) {
            neighbors.add(toSearchNode(current, goal, jump));
        }
        NeighborCandidate fall = fallCandidate(companion, current.pos(), next, direction, request);
        if (fall != null) {
            neighbors.add(toSearchNode(current, goal, fall));
        }
        NeighborCandidate breakCandidate = breakCandidate(companion, current.pos(), next, direction, request);
        if (breakCandidate != null) {
            neighbors.add(toSearchNode(current, goal, breakCandidate));
        }
    }

    private void appendClimbNeighbors(
        CompanionEntity companion,
        SearchNode current,
        BlockPos goal,
        NavigationRequest request,
        List<SearchNode> neighbors
    ) {
        BlockState feet = companion.getWorld().getBlockState(current.pos());
        BlockState below = companion.getWorld().getBlockState(current.pos().down());
        boolean climbable = isClimbable(feet) || isClimbable(below);
        if (!climbable) {
            return;
        }
        for (Direction direction : List.of(Direction.UP, Direction.DOWN)) {
            BlockPos target = current.pos().offset(direction);
            if (!withinSearchBounds(companion.getBlockPos(), goal, target)) {
                continue;
            }
            if (!isOccupiable(companion.getWorld(), target)) {
                continue;
            }
            double hazardCost = hazardCost(companion, target, request);
            neighbors.add(new SearchNode(
                target.toImmutable(),
                current.gScore() + 1.8D + hazardCost,
                heuristicForTest(target, goal),
                current,
                NodeAction.CLIMB,
                null,
                hazardCost
            ));
        }
    }

    private void appendSwimNeighbors(
        CompanionEntity companion,
        SearchNode current,
        BlockPos goal,
        NavigationRequest request,
        List<SearchNode> neighbors
    ) {
        if (!isWater(companion.getWorld().getBlockState(current.pos()))) {
            return;
        }
        for (Direction direction : Direction.values()) {
            BlockPos target = current.pos().offset(direction);
            if (!withinSearchBounds(companion.getBlockPos(), goal, target)) {
                continue;
            }
            if (!isOccupiable(companion.getWorld(), target) && !isWater(companion.getWorld().getBlockState(target))) {
                continue;
            }
            double hazardCost = hazardCost(companion, target, request);
            neighbors.add(new SearchNode(
                target.toImmutable(),
                current.gScore() + 2.2D + hazardCost,
                heuristicForTest(target, goal),
                current,
                NodeAction.SWIM,
                null,
                hazardCost
            ));
        }
    }

    private NeighborCandidate walkCandidate(CompanionEntity companion, BlockPos next, Direction direction, NavigationRequest request) {
        World world = companion.getWorld();
        if (!isOccupiable(world, next)) {
            return doorOrGateCandidate(world, next, direction, request);
        }
        if (!hasSupport(world, next.down())) {
            return null;
        }
        NodeAction action = doorActionFor(world, next, direction).orElse(NodeAction.WALK);
        double baseCost = "north".equals(direction.getName()) || "south".equals(direction.getName()) ? 1.0D : 1.0D;
        double hazardCost = hazardCost(companion, next, request);
        return new NeighborCandidate(next.toImmutable(), action, null, baseCost + hazardCost, hazardCost);
    }

    private NeighborCandidate jumpCandidate(
        CompanionEntity companion,
        BlockPos currentPos,
        BlockPos next,
        Direction direction,
        NavigationRequest request
    ) {
        World world = companion.getWorld();
        BlockPos jumpPos = next.up();
        if (!isOccupiable(world, jumpPos) || !isOccupiable(world, jumpPos.up())) {
            return null;
        }
        if (!hasSupport(world, jumpPos.down())) {
            return null;
        }
        if (!world.getBlockState(next).blocksMovement()) {
            return null;
        }
        double hazardCost = hazardCost(companion, jumpPos, request);
        return new NeighborCandidate(jumpPos.toImmutable(), NodeAction.JUMP, null, 1.8D + hazardCost, hazardCost);
    }

    private NeighborCandidate fallCandidate(
        CompanionEntity companion,
        BlockPos currentPos,
        BlockPos next,
        Direction direction,
        NavigationRequest request
    ) {
        World world = companion.getWorld();
        if (!isOccupiable(world, next) || hasSupport(world, next.down())) {
            return null;
        }
        for (int depth = 1; depth <= MAX_FALL_DEPTH; depth++) {
            BlockPos landing = next.down(depth);
            if (!isOccupiable(world, landing) || !isOccupiable(world, landing.up())) {
                continue;
            }
            if (!hasSupport(world, landing.down())) {
                continue;
            }
            double hazardCost = hazardCost(companion, landing, request) + Math.max(0.0D, depth - 1) * 0.8D;
            return new NeighborCandidate(landing.toImmutable(), NodeAction.FALL, null, 1.4D + depth + hazardCost, hazardCost);
        }
        return null;
    }

    private NeighborCandidate breakCandidate(
        CompanionEntity companion,
        BlockPos currentPos,
        BlockPos next,
        Direction direction,
        NavigationRequest request
    ) {
        if (!request.allowBreakBlock()) {
            return null;
        }
        World world = companion.getWorld();
        BlockState feet = world.getBlockState(next);
        BlockState head = world.getBlockState(next.up());
        if (!isBreakableObstacle(feet) || !isOccupiable(world, next.up())) {
            return null;
        }
        if (!hasSupport(world, next.down())) {
            return null;
        }
        double hazardCost = hazardCost(companion, next, request) + DANGER_COST_LIGHT;
        return new NeighborCandidate(next.toImmutable(), NodeAction.BREAK_BLOCK, next.toImmutable(), 2.6D + hazardCost, hazardCost);
    }

    private NeighborCandidate doorOrGateCandidate(World world, BlockPos pos, Direction direction, NavigationRequest request) {
        BlockState feet = world.getBlockState(pos);
        BlockState head = world.getBlockState(pos.up());
        if (feet.getBlock() instanceof DoorBlock || head.getBlock() instanceof DoorBlock) {
            if (hasSupport(world, pos.down()) && isOccupiable(world, pos.up())) {
                return new NeighborCandidate(pos.toImmutable(), NodeAction.OPEN_DOOR, pos.toImmutable(), 1.2D, 0.0D);
            }
        }
        if (feet.getBlock() instanceof FenceGateBlock || head.getBlock() instanceof FenceGateBlock) {
            if (hasSupport(world, pos.down()) && isOccupiable(world, pos.up())) {
                return new NeighborCandidate(pos.toImmutable(), NodeAction.OPEN_GATE, pos.toImmutable(), 1.2D, 0.0D);
            }
        }
        if (feet.getBlock() instanceof TrapdoorBlock || head.getBlock() instanceof TrapdoorBlock) {
            if (hasSupport(world, pos.down()) && isOccupiable(world, pos.up())) {
                return new NeighborCandidate(pos.toImmutable(), NodeAction.OPEN_TRAPDOOR, pos.toImmutable(), 1.3D, 0.0D);
            }
        }
        return null;
    }

    private SearchNode toSearchNode(SearchNode current, BlockPos goal, NeighborCandidate candidate) {
        return new SearchNode(
            candidate.pos(),
            current.gScore() + candidate.cost(),
            heuristicForTest(candidate.pos(), goal),
            current,
            candidate.action(),
            candidate.operationPos(),
            candidate.hazardCost()
        );
    }

    private PathPlan buildPlan(SearchNode terminalNode, int expandedNodes) {
        ArrayList<PathNode> reversed = new ArrayList<>();
        SearchNode cursor = terminalNode;
        double hazardCost = 0.0D;
        int breakActions = 0;
        int doorActions = 0;
        while (cursor != null) {
            reversed.add(new PathNode(cursor.pos(), cursor.action(), cursor.operationPos()));
            hazardCost += cursor.hazardCost();
            if (cursor.action() == NodeAction.BREAK_BLOCK) {
                breakActions++;
            } else if (cursor.action() == NodeAction.OPEN_DOOR || cursor.action() == NodeAction.OPEN_GATE || cursor.action() == NodeAction.OPEN_TRAPDOOR) {
                doorActions++;
            }
            cursor = cursor.parent();
        }
        ArrayList<PathNode> nodes = new ArrayList<>(reversed.size());
        for (int index = reversed.size() - 1; index >= 0; index--) {
            nodes.add(reversed.get(index));
        }
        List<PathNode> smoothed = smooth(nodes);
        return new PathPlan(
            List.copyOf(smoothed),
            terminalNode.gScore(),
            new PathStats(smoothed.size(), expandedNodes, hazardCost, breakActions, doorActions)
        );
    }

    private List<PathNode> smooth(List<PathNode> nodes) {
        if (nodes.size() <= 2) {
            return nodes;
        }
        ArrayList<PathNode> smoothed = new ArrayList<>();
        smoothed.add(nodes.get(0));
        for (int index = 1; index < nodes.size() - 1; index++) {
            PathNode previous = smoothed.get(smoothed.size() - 1);
            PathNode current = nodes.get(index);
            PathNode next = nodes.get(index + 1);
            if (previous.action() == NodeAction.WALK
                && current.action() == NodeAction.WALK
                && next.action() == NodeAction.WALK
                && isCollinear(previous.pos(), current.pos(), next.pos())) {
                continue;
            }
            smoothed.add(current);
        }
        smoothed.add(nodes.get(nodes.size() - 1));
        return smoothed;
    }

    private boolean isCollinear(BlockPos left, BlockPos mid, BlockPos right) {
        int dx1 = mid.getX() - left.getX();
        int dz1 = mid.getZ() - left.getZ();
        int dx2 = right.getX() - mid.getX();
        int dz2 = right.getZ() - mid.getZ();
        return Integer.signum(dx1) == Integer.signum(dx2)
            && Integer.signum(dz1) == Integer.signum(dz2)
            && left.getY() == mid.getY()
            && mid.getY() == right.getY();
    }

    private boolean prepareWaypoint(CompanionEntity companion, PathNode node, double requestedSpeed) {
        if (node.action() == NodeAction.BREAK_BLOCK && node.operationPos() != null) {
            tryBreakObstacle(companion, node.operationPos());
        } else if (node.action() == NodeAction.OPEN_DOOR || node.action() == NodeAction.OPEN_GATE || node.action() == NodeAction.OPEN_TRAPDOOR) {
            openPassage(companion, node.operationPos() == null ? node.pos() : node.operationPos());
        }
        return companion.getNavigation().startMovingTo(
            node.pos().getX() + 0.5D,
            node.pos().getY(),
            node.pos().getZ() + 0.5D,
            nodeSpeed(node.action(), requestedSpeed)
        );
    }

    private void issueCurrentWaypoint(CompanionEntity companion, ExecutionState state) {
        if (state.currentIndex() >= state.plan().nodes().size()) {
            return;
        }
        prepareWaypoint(companion, state.plan().nodes().get(state.currentIndex()), state.request().speed());
    }

    private void complete(CompanionEntity companion, ExecutionState state) {
        this.activeExecutions.remove(companion.getUuid());
        companion.getNavigation().stop();
        companion.getBehaviorSettings().setLastWorkCycleSummary(
            "path:completed:target=" + pos(state.request().target())
                + ":cost=" + formatCost(state.plan().totalCost())
        );
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
            true,
            "path:completed:target=" + pos(state.request().target()) + ":cost=" + formatCost(state.plan().totalCost()),
            "completed",
            companion.getWorld().getTime()
        );
    }

    private void fail(CompanionEntity companion, String reason, BlockPos target) {
        this.activeExecutions.remove(companion.getUuid());
        companion.getNavigation().stop();
        String detail = "path:failed:reason=" + sanitize(reason) + ":target=" + pos(target);
        companion.getBehaviorSettings().setLastWorkCycleSummary(detail);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(false, detail, "failed", companion.getWorld().getTime());
    }

    private void rememberStats(PathStats stats) {
        this.recentStats.addFirst(stats);
        while (this.recentStats.size() > RECENT_STATS_LIMIT) {
            this.recentStats.removeLast();
        }
    }

    private boolean isReached(CompanionEntity companion, BlockPos target) {
        return companion.squaredDistanceTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D) <= WAYPOINT_REACH_DISTANCE_SQ;
    }

    private BlockPos normalizeGoal(World world, BlockPos target) {
        if (hasSupport(world, target.down()) && isOccupiable(world, target) && isOccupiable(world, target.up())) {
            return target.toImmutable();
        }
        for (int offset = 1; offset <= 2; offset++) {
            BlockPos lowered = target.down(offset);
            if (hasSupport(world, lowered.down()) && isOccupiable(world, lowered) && isOccupiable(world, lowered.up())) {
                return lowered.toImmutable();
            }
        }
        for (int offset = 1; offset <= 2; offset++) {
            BlockPos raised = target.up(offset);
            if (hasSupport(world, raised.down()) && isOccupiable(world, raised) && isOccupiable(world, raised.up())) {
                return raised.toImmutable();
            }
        }
        return target.toImmutable();
    }

    private boolean isGoalReached(BlockPos current, BlockPos goal) {
        return isGoalReachedForTest(current, goal);
    }

    private boolean withinSearchBounds(BlockPos origin, BlockPos goal, BlockPos candidate) {
        int minX = Math.min(origin.getX(), goal.getX()) - MAX_HORIZONTAL_SEARCH_RADIUS;
        int maxX = Math.max(origin.getX(), goal.getX()) + MAX_HORIZONTAL_SEARCH_RADIUS;
        int minZ = Math.min(origin.getZ(), goal.getZ()) - MAX_HORIZONTAL_SEARCH_RADIUS;
        int maxZ = Math.max(origin.getZ(), goal.getZ()) + MAX_HORIZONTAL_SEARCH_RADIUS;
        int minY = Math.min(origin.getY(), goal.getY()) - MAX_VERTICAL_SEARCH_RADIUS;
        int maxY = Math.max(origin.getY(), goal.getY()) + MAX_VERTICAL_SEARCH_RADIUS;
        return candidate.getX() >= minX
            && candidate.getX() <= maxX
            && candidate.getZ() >= minZ
            && candidate.getZ() <= maxZ
            && candidate.getY() >= minY
            && candidate.getY() <= maxY;
    }

    private boolean isOccupiable(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.isAir()) {
            return true;
        }
        Block block = state.getBlock();
        if (block instanceof DoorBlock door) {
            return state.get(DoorBlock.OPEN);
        }
        if (block instanceof FenceGateBlock) {
            return state.get(FenceGateBlock.OPEN);
        }
        if (block instanceof TrapdoorBlock) {
            return state.get(TrapdoorBlock.OPEN);
        }
        return !state.blocksMovement()
            || state.isOf(Blocks.WATER)
            || state.isOf(Blocks.COBWEB)
            || state.isOf(Blocks.VINE)
            || block instanceof LadderBlock;
    }

    private boolean hasSupport(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return state.blocksMovement()
            || state.isOf(Blocks.WATER)
            || state.isOf(Blocks.LADDER)
            || state.isOf(Blocks.VINE);
    }

    private boolean isClimbable(BlockState state) {
        return state.isOf(Blocks.LADDER)
            || state.isOf(Blocks.VINE)
            || state.getBlock() instanceof LadderBlock;
    }

    private boolean isWater(BlockState state) {
        return state.isOf(Blocks.WATER) || !state.getFluidState().isEmpty() && state.getFluidState().isStill();
    }

    private boolean isBreakableObstacle(BlockState state) {
        if (state.isAir() || !state.blocksMovement()) {
            return false;
        }
        if (state.isOf(Blocks.BEDROCK)
            || state.isOf(Blocks.OBSIDIAN)
            || state.isOf(Blocks.CRYING_OBSIDIAN)
            || state.isOf(Blocks.REINFORCED_DEEPSLATE)
            || state.getBlock() instanceof LeavesBlock) {
            return false;
        }
        return !state.isOf(Blocks.OBSIDIAN)
            && !state.isOf(Blocks.CRYING_OBSIDIAN)
            && !state.isOf(Blocks.ANCIENT_DEBRIS)
            && !state.isOf(Blocks.NETHERITE_BLOCK)
            && !state.isOf(Blocks.END_PORTAL_FRAME);
    }

    private Optional<NodeAction> doorActionFor(World world, BlockPos pos, Direction direction) {
        BlockState feet = world.getBlockState(pos);
        BlockState head = world.getBlockState(pos.up());
        if (feet.getBlock() instanceof DoorBlock || head.getBlock() instanceof DoorBlock) {
            return Optional.of(NodeAction.OPEN_DOOR);
        }
        if (feet.getBlock() instanceof FenceGateBlock || head.getBlock() instanceof FenceGateBlock) {
            return Optional.of(NodeAction.OPEN_GATE);
        }
        if (feet.getBlock() instanceof TrapdoorBlock || head.getBlock() instanceof TrapdoorBlock) {
            return Optional.of(NodeAction.OPEN_TRAPDOOR);
        }
        return Optional.empty();
    }

    private void tryBreakObstacle(CompanionEntity companion, BlockPos obstaclePos) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }
        if (obstaclePos == null || companion.squaredDistanceTo(obstaclePos.getX() + 0.5D, obstaclePos.getY(), obstaclePos.getZ() + 0.5D) > 9.0D) {
            return;
        }
        BlockState state = serverWorld.getBlockState(obstaclePos);
        if (!isBreakableObstacle(state)) {
            return;
        }
        companion.setCurrentHand(Hand.MAIN_HAND);
        companion.swingHand(Hand.MAIN_HAND);
        serverWorld.breakBlock(obstaclePos, false, companion);
    }

    private void openPassage(CompanionEntity companion, BlockPos pos) {
        if (pos == null) {
            return;
        }
        BlockState state = companion.getWorld().getBlockState(pos);
        if (state.getBlock() instanceof DoorBlock && !state.get(DoorBlock.OPEN)) {
            companion.getWorld().setBlockState(pos, state.with(DoorBlock.OPEN, true), Block.NOTIFY_ALL);
            return;
        }
        if (state.getBlock() instanceof FenceGateBlock && !state.get(FenceGateBlock.OPEN)) {
            companion.getWorld().setBlockState(pos, state.with(FenceGateBlock.OPEN, true), Block.NOTIFY_ALL);
            return;
        }
        if (state.getBlock() instanceof TrapdoorBlock && !state.get(TrapdoorBlock.OPEN)) {
            companion.getWorld().setBlockState(pos, state.with(TrapdoorBlock.OPEN, true), Block.NOTIFY_ALL);
        }
    }

    private double nodeSpeed(NodeAction action, double requestedSpeed) {
        return switch (action) {
            case JUMP, BREAK_BLOCK -> Math.max(0.9D, requestedSpeed);
            case FALL -> Math.max(0.8D, requestedSpeed);
            case SWIM, CLIMB -> Math.max(0.75D, requestedSpeed);
            default -> Math.max(1.0D, requestedSpeed);
        };
    }

    private double hazardCost(CompanionEntity companion, BlockPos pos, NavigationRequest request) {
        World world = companion.getWorld();
        double cost = 0.0D;
        BlockState feet = world.getBlockState(pos);
        BlockState below = world.getBlockState(pos.down());
        if (isSevereDanger(feet) || isSevereDanger(below)) {
            cost += request.preferSafePath() ? DANGER_COST_STRONG : DANGER_COST_MEDIUM;
        }
        if (isModerateDanger(feet) || isModerateDanger(below)) {
            cost += DANGER_COST_MEDIUM;
        }
        if (isLightDanger(feet) || isLightDanger(below)) {
            cost += DANGER_COST_LIGHT;
        }
        if (request.preferSafePath() && cliffDrop(world, pos) > 3) {
            cost += DANGER_COST_STRONG;
        } else if (cliffDrop(world, pos) > 1) {
            cost += DANGER_COST_LIGHT;
        }
        if (world.getLightLevel(pos) <= 3 && (world.isNight() || world.getLightLevel(net.minecraft.world.LightType.SKY, pos) <= 0)) {
            cost += DANGER_COST_LIGHT;
        }
        if (request.avoidHostiles()) {
            Box area = new Box(pos).expand(3.0D, 1.0D, 3.0D);
            long nearbyHostiles = world.getOtherEntities(companion, area, entity -> entity instanceof HostileEntity && entity.isAlive()).size();
            cost += nearbyHostiles * HOSTILE_ENTITY_COST;
        }
        if (request.playerCommandPriority()) {
            cost *= 0.85D;
        }
        return cost;
    }

    private int cliffDrop(World world, BlockPos pos) {
        int depth = 0;
        BlockPos cursor = pos.down();
        while (depth < 6 && world.getBlockState(cursor).isAir()) {
            depth++;
            cursor = cursor.down();
        }
        return depth;
    }

    private boolean isSevereDanger(BlockState state) {
        return state.isOf(Blocks.LAVA)
            || state.isOf(Blocks.MAGMA_BLOCK)
            || state.isOf(Blocks.FIRE)
            || state.isOf(Blocks.SOUL_FIRE)
            || state.isOf(Blocks.CAMPFIRE)
            || state.isOf(Blocks.SOUL_CAMPFIRE)
            || state.isOf(Blocks.TNT);
    }

    private boolean isModerateDanger(BlockState state) {
        return state.isOf(Blocks.CACTUS)
            || state.isOf(Blocks.SWEET_BERRY_BUSH)
            || state.isOf(Blocks.WITHER_ROSE)
            || state.isOf(Blocks.COBWEB)
            || state.isOf(Blocks.POWDER_SNOW);
    }

    private boolean isLightDanger(BlockState state) {
        return state.isOf(Blocks.WATER)
            || state.isOf(Blocks.SOUL_SAND)
            || state.isOf(Blocks.SOUL_SOIL)
            || state.isOf(Blocks.MOSS_CARPET)
            || state.isOf(Blocks.SNOW);
    }

    private String sanitize(String raw) {
        if (raw == null || raw.isBlank()) {
            return "unknown";
        }
        StringBuilder builder = new StringBuilder();
        String normalized = raw.toLowerCase(Locale.ROOT);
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

    private String pos(BlockPos pos) {
        if (pos == null) {
            return "unknown";
        }
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private String formatCost(double cost) {
        return String.format(Locale.ROOT, "%.1f", cost);
    }

    public enum ExecutionStatus {
        IDLE,
        RUNNING,
        REPLANNING,
        COMPLETED,
        FAILED
    }

    public enum NodeAction {
        WALK,
        JUMP,
        FALL,
        SWIM,
        CLIMB,
        OPEN_DOOR,
        OPEN_GATE,
        OPEN_TRAPDOOR,
        BREAK_BLOCK
    }

    public record NavigationRequest(
        BlockPos target,
        double speed,
        boolean allowBreakBlock,
        boolean preferSafePath,
        boolean avoidHostiles,
        boolean playerCommandPriority,
        String reason
    ) {
        public static NavigationRequest basic(BlockPos target, double speed, String reason) {
            return new NavigationRequest(
                target == null ? BlockPos.ORIGIN : target.toImmutable(),
                Math.max(0.6D, speed),
                true,
                true,
                true,
                false,
                reason == null ? "" : reason
            );
        }
    }

    public record PathNode(BlockPos pos, NodeAction action, BlockPos operationPos) {
    }

    public record PathPlan(List<PathNode> nodes, double totalCost, PathStats stats) {
    }

    public record PathStats(int nodeCount, int expandedNodes, double hazardCost, int breakActions, int doorActions) {
    }

    public record ExecutionState(
        PathPlan plan,
        NavigationRequest request,
        int currentIndex,
        BlockPos lastProgressPos,
        long startedAtTick,
        long lastProgressTick,
        long lastRepathTick,
        int failureCount,
        ExecutionStatus status
    ) {
        ExecutionState withIndex(int nextIndex) {
            return new ExecutionState(
                this.plan,
                this.request,
                nextIndex,
                this.lastProgressPos,
                this.startedAtTick,
                this.lastProgressTick,
                this.lastRepathTick,
                this.failureCount,
                this.status
            );
        }

        ExecutionState withProgress(BlockPos progressPos, long tick) {
            return new ExecutionState(
                this.plan,
                this.request,
                this.currentIndex,
                progressPos,
                this.startedAtTick,
                Math.max(this.lastProgressTick, tick),
                this.lastRepathTick,
                this.failureCount,
                this.status
            );
        }

        ExecutionState withRepathTick(long tick) {
            return new ExecutionState(
                this.plan,
                this.request,
                this.currentIndex,
                this.lastProgressPos,
                this.startedAtTick,
                this.lastProgressTick,
                Math.max(this.lastRepathTick, tick),
                this.failureCount,
                ExecutionStatus.REPLANNING
            );
        }

        ExecutionState withFailureCount(int nextFailureCount) {
            return new ExecutionState(
                this.plan,
                this.request,
                this.currentIndex,
                this.lastProgressPos,
                this.startedAtTick,
                this.lastProgressTick,
                this.lastRepathTick,
                nextFailureCount,
                this.status
            );
        }
    }

    private record SearchNode(
        BlockPos pos,
        double gScore,
        double heuristic,
        SearchNode parent,
        NodeAction action,
        BlockPos operationPos,
        double hazardCost
    ) {
        double fScore() {
            return this.gScore + this.heuristic;
        }
    }

    private record NeighborCandidate(BlockPos pos, NodeAction action, BlockPos operationPos, double cost, double hazardCost) {
    }
}
