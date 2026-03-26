package dev.aicompanion.mod.skill.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.biome.Biome;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

/**
 * Explore in a direction with frontier-based area tracking,
 * biome change detection, cave detection, and anchor-based return.
 */
public final class ExploreSkill implements Skill {

    // --- exploration parameters ---
    private static final double ARRIVAL_DISTANCE_SQ = 9.0D;
    private static final int EXPLORE_RANGE = 50;
    private static final int FRONTIER_CELL_SIZE = 8;
    private static final int MAX_OWNER_DISTANCE_SQ = 2500; // 50 blocks
    private static final int EXECUTION_TIMEOUT_TICKS = 2400; // 120 seconds

    // --- stuck detection ---
    private static final int STALL_IDLE_TICKS = 40;
    private static final int STALL_ACTIVE_TICKS = 100;
    private static final int MAX_CONSECUTIVE_FAILURES = 3;

    // --- biome / cave / discovery detection ---
    private static final int BIOME_CHECK_INTERVAL = 200;
    private static final int CAVE_CHECK_INTERVAL = 200;
    private static final int CAVE_Y_THRESHOLD = 50;
    private static final int BIOME_BOUNDARY_SCAN = 16;
    private static final int CAVE_MAP_MAX_DEPTH = 32;
    private static final int DISCOVERY_SCAN_RANGE = 8;
    private static final long DISCOVERY_INTERVAL = 600;

    // state
    private BlockPos currentTarget;
    private BlockPos anchor;  // starting position (return point)
    private final String direction;
    private int totalTicks;

    // frontier tracking
    private final Set<Long> visitedCells = new HashSet<>();
    private final Queue<BlockPos> frontierQueue = new ArrayDeque<>();

    // stuck / progress
    private Vec3d lastProgressPos;
    private long lastProgressTick;
    private int consecutiveFailures;

    // biome detection
    private String lastBiome = "";
    private int biomeCooldown;
    private String detectedBiomeChange;

    // cave detection
    private boolean inCave;
    private int caveCooldown;
    private String caveEvent;

    // biome boundary detection (from BiomeBoundaryDetector)
    private String detectedBiomeBoundary;

    // cave mapping (from CaveMapper)
    private int caveBranches;
    private int caveDeadEnds;

    // secret discovery (from SecretLocationDiscovery)
    private long lastDiscoveryTick;
    private final Set<String> discoveredLocations = new LinkedHashSet<>();
    private String discoveryEvent;

    // direction rotation for default (no direction specified)
    private static final String[] CARDINAL_DIRS = {"north", "east", "south", "west", "northeast", "southwest", "northwest", "southeast"};
    private int lastDirectionIndex = -1;

    public ExploreSkill(CompanionEntity companion, String direction) {
        this.direction = direction == null ? "" : direction.toLowerCase();
        this.anchor = companion.getBlockPos().toImmutable();
        this.currentTarget = computeDirectionalTarget(companion, this.direction);
        this.lastProgressPos = companion.getPos();
        markVisited(companion.getBlockPos());
    }

    /**
     * Deferred-init constructor for registry creation (companion not available yet).
     * Anchor and target are computed on the first tick() call.
     */
    public ExploreSkill(String direction) {
        this.direction = direction == null ? "" : direction.toLowerCase();
        this.anchor = null;
        this.currentTarget = null;
        this.lastProgressPos = null;
    }

    @Override
    public String name() {
        return "explore";
    }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("explore")
            .controls(ControlLane.MOVE, ControlLane.LOOK)
            .timeoutTicks(2400)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.STUCK, FailureCode.NO_PATH)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        // On first tick, check if ctx provides a direction override
        if (this.anchor == null && ctx != null && ctx.args() != null) {
            JsonObject args = ctx.args();
            if (args.has("direction")) {
                String dirOverride = args.get("direction").getAsString();
                if (dirOverride != null && !dirOverride.isBlank()) {
                    // Re-init with direction from context
                    this.anchor = companion.getBlockPos().toImmutable();
                    this.currentTarget = computeDirectionalTarget(companion, dirOverride.toLowerCase());
                    this.lastProgressPos = companion.getPos();
                    markVisited(companion.getBlockPos());
                }
            }
        }
        return tickInternal(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        return tickInternal(companion);
    }

    private SkillResult tickInternal(CompanionEntity companion) {
        // Deferred initialization for registry-created instances
        if (this.anchor == null) {
            this.anchor = companion.getBlockPos().toImmutable();
            this.currentTarget = computeDirectionalTarget(companion, this.direction);
            this.lastProgressPos = companion.getPos();
            markVisited(companion.getBlockPos());
        }

        this.totalTicks++;

        // --- timeout ---
        if (this.totalTicks > EXECUTION_TIMEOUT_TICKS) {
            return SkillResult.failed("exploration timeout");
        }

        // --- anchor check: return if too far from start ---
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner != null && companion.squaredDistanceTo(owner) > MAX_OWNER_DISTANCE_SQ) {
            companion.getNavigation().startMovingTo(owner, 1.2);
            return SkillResult.running("returning to owner (too far)");
        }

        // --- biome change detection ---
        tickBiomeDetection(companion);

        // --- cave detection ---
        tickCaveDetection(companion);

        // --- biome boundary detection ---
        tickBiomeBoundaryDetection(companion);

        // --- secret location discovery ---
        tickDiscovery(companion);

        // --- arrival at current target ---
        double distSq = companion.squaredDistanceTo(
                currentTarget.getX() + 0.5, companion.getY(), currentTarget.getZ() + 0.5);

        if (distSq <= ARRIVAL_DISTANCE_SQ) {
            markVisited(currentTarget);
            this.consecutiveFailures = 0;

            // Build result summary
            StringBuilder summary = new StringBuilder("explored to " + currentTarget.toShortString());
            if (this.detectedBiomeChange != null) {
                summary.append(", entered biome: ").append(this.detectedBiomeChange);
                this.detectedBiomeChange = null;
            }
            if (this.caveEvent != null) {
                summary.append(", ").append(this.caveEvent);
                this.caveEvent = null;
            }
            if (this.detectedBiomeBoundary != null) {
                summary.append(", biome boundary: ").append(this.detectedBiomeBoundary);
                this.detectedBiomeBoundary = null;
            }
            if (this.discoveryEvent != null) {
                summary.append(", discovery: ").append(this.discoveryEvent);
                this.discoveryEvent = null;
            }
            if (this.inCave && this.caveBranches > 0) {
                summary.append(", cave branches=").append(this.caveBranches)
                    .append(" dead_ends=").append(this.caveDeadEnds);
            }

            // Try next frontier target
            BlockPos nextTarget = pickNextFrontier(companion);
            if (nextTarget != null) {
                this.currentTarget = nextTarget;
                resetProgress(companion);
                return SkillResult.running(summary.toString() + " -> next frontier");
            }

            return SkillResult.success(summary.toString());
        }

        // --- progress / stall detection ---
        double progressDistSq = companion.getPos().squaredDistanceTo(this.lastProgressPos);
        boolean navIdle = companion.getNavigation().isIdle();
        if (progressDistSq >= 4.0) {
            resetProgress(companion);
        } else {
            long stalledTicks = this.totalTicks - (long) this.lastProgressTick;
            long threshold = navIdle ? STALL_IDLE_TICKS : STALL_ACTIVE_TICKS;
            if (stalledTicks >= threshold) {
                // Can't reach current target
                this.consecutiveFailures++;
                if (this.consecutiveFailures >= MAX_CONSECUTIVE_FAILURES) {
                    return SkillResult.failed("stuck, " + MAX_CONSECUTIVE_FAILURES + " unreachable targets");
                }
                markVisited(currentTarget);
                BlockPos nextTarget = pickNextFrontier(companion);
                if (nextTarget != null) {
                    this.currentTarget = nextTarget;
                    resetProgress(companion);
                } else {
                    return SkillResult.failed("no reachable frontier left");
                }
            }
        }

        // --- navigate ---
        companion.getNavigation().startMovingTo(
                currentTarget.getX() + 0.5, companion.getY(), currentTarget.getZ() + 0.5, 1.05);

        StringBuilder status = new StringBuilder("exploring toward " + currentTarget.toShortString());
        if (this.detectedBiomeChange != null) {
            status.append(" [new biome: ").append(this.detectedBiomeChange).append("]");
        }
        if (this.inCave) {
            status.append(" [underground]");
        }
        return SkillResult.running(status.toString());
    }

    // ──────────────── direction parsing ────────────────

    private BlockPos computeDirectionalTarget(CompanionEntity companion, String dir) {
        int dx = 0, dz = 0;
        switch (dir) {
            case "north", "n" -> dz = -EXPLORE_RANGE;
            case "south", "s" -> dz = EXPLORE_RANGE;
            case "east", "e" -> dx = EXPLORE_RANGE;
            case "west", "w" -> dx = -EXPLORE_RANGE;
            case "northeast", "ne" -> { dx = EXPLORE_RANGE; dz = -EXPLORE_RANGE; }
            case "northwest", "nw" -> { dx = -EXPLORE_RANGE; dz = -EXPLORE_RANGE; }
            case "southeast", "se" -> { dx = EXPLORE_RANGE; dz = EXPLORE_RANGE; }
            case "southwest", "sw" -> { dx = -EXPLORE_RANGE; dz = EXPLORE_RANGE; }
            case "ahead", "forward" -> {
                float yaw = companion.getYaw();
                float rad = yaw * ((float) Math.PI / 180.0F);
                dx = (int) (-MathHelper.sin(rad) * EXPLORE_RANGE);
                dz = (int) (MathHelper.cos(rad) * EXPLORE_RANGE);
            }
            case "left" -> {
                float yaw = companion.getYaw() - 90.0F;
                float rad = yaw * ((float) Math.PI / 180.0F);
                dx = (int) (-MathHelper.sin(rad) * EXPLORE_RANGE);
                dz = (int) (MathHelper.cos(rad) * EXPLORE_RANGE);
            }
            case "right" -> {
                float yaw = companion.getYaw() + 90.0F;
                float rad = yaw * ((float) Math.PI / 180.0F);
                dx = (int) (-MathHelper.sin(rad) * EXPLORE_RANGE);
                dz = (int) (MathHelper.cos(rad) * EXPLORE_RANGE);
            }
            case "back", "behind" -> {
                float yaw = companion.getYaw() + 180.0F;
                float rad = yaw * ((float) Math.PI / 180.0F);
                dx = (int) (-MathHelper.sin(rad) * EXPLORE_RANGE);
                dz = (int) (MathHelper.cos(rad) * EXPLORE_RANGE);
            }
            default -> {
                // Try to find a biome boundary direction for interesting exploration
                String smartDir = findBiomeBoundaryDirection(companion);
                if (smartDir != null) {
                    return computeDirectionalTarget(companion, smartDir);
                }
                // Rotate through cardinal directions to ensure variety
                this.lastDirectionIndex = (this.lastDirectionIndex + 1) % CARDINAL_DIRS.length;
                return computeDirectionalTarget(companion, CARDINAL_DIRS[this.lastDirectionIndex]);
            }
        }
        return companion.getBlockPos().add(dx, 0, dz);
    }

    /**
     * Scan for a nearby biome boundary and return the cardinal direction toward it.
     * Returns null if no boundary found within scan range.
     */
    private String findBiomeBoundaryDirection(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) return null;
        BlockPos center = companion.getBlockPos();
        String originBiome = serverWorld.getBiome(center).getKey()
            .map(k -> k.getValue().getPath()).orElse("unknown");

        // Sample in 8 directions at medium distance to find a different biome
        int scanDist = 32;
        String[][] dirSamples = {
            {"north", "0", "-1"}, {"south", "0", "1"},
            {"east", "1", "0"}, {"west", "-1", "0"},
            {"northeast", "1", "-1"}, {"northwest", "-1", "-1"},
            {"southeast", "1", "1"}, {"southwest", "-1", "1"}
        };
        for (String[] sample : dirSamples) {
            int sx = Integer.parseInt(sample[1]) * scanDist;
            int sz = Integer.parseInt(sample[2]) * scanDist;
            BlockPos probe = center.add(sx, 0, sz);
            if (!serverWorld.isChunkLoaded(probe)) continue;
            String probeBiome = serverWorld.getBiome(probe).getKey()
                .map(k -> k.getValue().getPath()).orElse("unknown");
            if (!originBiome.equals(probeBiome)) {
                return sample[0]; // head toward different biome
            }
        }
        return null;
    }

    // ──────────────── frontier tracking ────────────────

    private long cellKey(BlockPos pos) {
        int cx = Math.floorDiv(pos.getX(), FRONTIER_CELL_SIZE);
        int cz = Math.floorDiv(pos.getZ(), FRONTIER_CELL_SIZE);
        return ((long) cx << 32) | (cz & 0xFFFFFFFFL);
    }

    private void markVisited(BlockPos pos) {
        this.visitedCells.add(cellKey(pos));
    }

    private boolean isVisited(BlockPos pos) {
        return this.visitedCells.contains(cellKey(pos));
    }

    private BlockPos pickNextFrontier(CompanionEntity companion) {
        // Replenish frontier if empty
        if (this.frontierQueue.isEmpty()) {
            replenishFrontier(companion.getBlockPos());
        }

        while (!this.frontierQueue.isEmpty()) {
            BlockPos candidate = this.frontierQueue.poll();
            if (!isVisited(candidate)) {
                // Check it's within reasonable range of anchor
                if (candidate.isWithinDistance(this.anchor, EXPLORE_RANGE + 10)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private void replenishFrontier(BlockPos center) {
        // Generate frontier candidates in a ring around current position
        for (int angle = 0; angle < 360; angle += 45) {
            float rad = angle * ((float) Math.PI / 180.0F);
            for (int dist = FRONTIER_CELL_SIZE; dist <= EXPLORE_RANGE; dist += FRONTIER_CELL_SIZE) {
                int fx = center.getX() + (int) (MathHelper.cos(rad) * dist);
                int fz = center.getZ() + (int) (MathHelper.sin(rad) * dist);
                BlockPos frontier = new BlockPos(fx, center.getY(), fz);
                if (!isVisited(frontier)) {
                    this.frontierQueue.add(frontier);
                }
            }
        }
    }

    // ──────────────── biome change detection ────────────────

    private void tickBiomeDetection(CompanionEntity companion) {
        if (this.biomeCooldown > 0) {
            this.biomeCooldown--;
            return;
        }
        if (companion.getWorld().isClient()) return;
        this.biomeCooldown = BIOME_CHECK_INTERVAL;

        RegistryEntry<Biome> entry = companion.getWorld().getBiome(companion.getBlockPos());
        String biome = entry.getKey().map(k -> k.getValue().getPath()).orElse("unknown");
        if (!biome.equals(this.lastBiome) && !this.lastBiome.isEmpty()) {
            this.detectedBiomeChange = biome;
        }
        this.lastBiome = biome;
    }

    // ──────────────── cave detection ────────────────

    private void tickCaveDetection(CompanionEntity companion) {
        if (this.caveCooldown > 0) {
            this.caveCooldown--;
            return;
        }
        this.caveCooldown = CAVE_CHECK_INTERVAL;

        boolean underground = companion.getBlockY() < CAVE_Y_THRESHOLD
                && !companion.getWorld().isSkyVisible(companion.getBlockPos());
        if (underground && !this.inCave) {
            this.caveEvent = "entered cave at y=" + companion.getBlockY();
            this.inCave = true;
        } else if (!underground && this.inCave) {
            this.caveEvent = "exited cave";
            this.inCave = false;
        }
    }

    // ──────────────── progress tracking ────────────────

    private void resetProgress(CompanionEntity companion) {
        this.lastProgressPos = companion.getPos();
        this.lastProgressTick = this.totalTicks;
    }

    // ──────────────── biome boundary detection (from BiomeBoundaryDetector) ────────────────

    private void tickBiomeBoundaryDetection(CompanionEntity companion) {
        if (this.biomeCooldown > 0 || companion.getWorld().isClient()) return;
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) return;

        String originBiome = serverWorld.getBiome(companion.getBlockPos()).getKey()
            .map(k -> k.getValue().getPath()).orElse("unknown");

        for (Direction dir : Direction.Type.HORIZONTAL) {
            for (int step = 1; step <= BIOME_BOUNDARY_SCAN; step++) {
                BlockPos candidate = companion.getBlockPos().offset(dir, step);
                String candidateBiome = serverWorld.getBiome(candidate).getKey()
                    .map(k -> k.getValue().getPath()).orElse("unknown");
                if (!originBiome.equals(candidateBiome)) {
                    this.detectedBiomeBoundary = originBiome + " -> " + candidateBiome
                        + " at " + candidate.toShortString();
                    return;
                }
            }
        }
    }

    // ──────────────── cave mapping (from CaveMapper) ────────────────

    private void tickCaveMappingIfUnderground(CompanionEntity companion) {
        if (!this.inCave) return;
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) return;

        BlockPos entrance = companion.getBlockPos();
        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        queue.add(entrance.toImmutable());
        int branches = 0;
        int deadEnds = 0;
        int maxBlocks = 512;

        while (!queue.isEmpty() && visited.size() < maxBlocks) {
            BlockPos current = queue.poll();
            if (!visited.add(current)) continue;
            if (Math.abs(current.getY() - entrance.getY()) > CAVE_MAP_MAX_DEPTH) continue;

            BlockState state = serverWorld.getBlockState(current);
            if (!state.isAir() && !state.isOf(Blocks.CAVE_AIR)) continue;

            int openNeighbors = 0;
            for (Direction dir : Direction.values()) {
                BlockPos neighbor = current.offset(dir);
                BlockState nState = serverWorld.getBlockState(neighbor);
                if (nState.isAir() || nState.isOf(Blocks.CAVE_AIR)) {
                    openNeighbors++;
                    if (!visited.contains(neighbor)) queue.add(neighbor.toImmutable());
                }
            }
            if (openNeighbors >= 3) branches++;
            else if (openNeighbors <= 1) deadEnds++;
        }

        this.caveBranches = branches;
        this.caveDeadEnds = deadEnds;
    }

    // ──────────────── secret location discovery (from SecretLocationDiscovery) ────────────────

    private void tickDiscovery(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) return;
        long tick = serverWorld.getTime();
        if (this.lastDiscoveryTick != 0 && tick - this.lastDiscoveryTick < DISCOVERY_INTERVAL) return;
        this.lastDiscoveryTick = tick;

        BlockPos center = companion.getBlockPos();
        // Scan for hidden caves (3-wall enclosed air pockets on stone/deepslate)
        for (BlockPos pos : BlockPos.iterateOutwards(center, DISCOVERY_SCAN_RANGE, 6, DISCOVERY_SCAN_RANGE)) {
            if (!serverWorld.isChunkLoaded(pos)) continue;
            BlockState state = serverWorld.getBlockState(pos);
            if (!state.isAir()) continue;

            int solidNeighbors = 0;
            if (serverWorld.getBlockState(pos.north()).blocksMovement()) solidNeighbors++;
            if (serverWorld.getBlockState(pos.south()).blocksMovement()) solidNeighbors++;
            if (serverWorld.getBlockState(pos.east()).blocksMovement()) solidNeighbors++;
            if (serverWorld.getBlockState(pos.west()).blocksMovement()) solidNeighbors++;

            if (solidNeighbors >= 3) {
                BlockState below = serverWorld.getBlockState(pos.down());
                if (below.isOf(Blocks.STONE) || below.isOf(Blocks.DEEPSLATE)) {
                    String key = "cave:" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
                    if (this.discoveredLocations.add(key)) {
                        this.discoveryEvent = "hidden cave at " + pos.toShortString();
                        return;
                    }
                }
            }
        }

        // Scan for notable structure blocks (bell = village, nether_bricks = fortress)
        for (BlockPos pos : BlockPos.iterateOutwards(center, DISCOVERY_SCAN_RANGE, 4, DISCOVERY_SCAN_RANGE)) {
            if (!serverWorld.isChunkLoaded(pos)) continue;
            BlockState state = serverWorld.getBlockState(pos);
            String type = null;
            if (state.isOf(Blocks.BELL)) type = "village";
            else if (state.isOf(Blocks.NETHER_BRICKS)) type = "fortress";
            else if (state.isOf(Blocks.CHISELED_SANDSTONE) || state.isOf(Blocks.CUT_SANDSTONE)) type = "temple";

            if (type != null) {
                String key = type + ":" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
                if (this.discoveredLocations.add(key)) {
                    this.discoveryEvent = type + " at " + pos.toShortString();
                    return;
                }
            }
        }
    }
}
