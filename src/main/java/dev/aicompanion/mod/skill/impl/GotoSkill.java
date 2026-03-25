package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.LadderBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Optional;

/**
 * Move to target coordinates with progressive stuck recovery,
 * ladder climbing, door/fence-gate interaction, and re-pathing.
 */
public final class GotoSkill implements Skill {

    // --- arrival / timeout ---
    private static final double ARRIVAL_DISTANCE_SQ = 4.0D;
    private static final int EXECUTION_TIMEOUT_TICKS = 600; // 30 seconds

    // --- stuck recovery thresholds (ticks stationary) ---
    private static final int STUCK_REROUTE_TICKS = 20;
    private static final int STUCK_JUMP_TICKS = 35;
    private static final int STUCK_BREAK_TICKS = 50;
    private static final int STUCK_SWEEP_TICKS = 80;
    private static final int MAX_REPATH_ATTEMPTS = 2;

    // --- door interaction ---
    private static final int DOOR_CLOSE_DELAY = 30;

    // --- ladder ---
    private static final double LADDER_CLIMB_SPEED = 0.12;

    private final BlockPos target;
    private Vec3d lastPos = Vec3d.ZERO;
    private int stationaryTicks;
    private int repathCount;
    private int totalTicks;

    // door state
    private BlockPos openedDoorPos;
    private int doorCloseCountdown;

    public GotoSkill(int x, int y, int z) {
        this.target = new BlockPos(x, y, z);
    }

    /**
     * Create a GotoSkill from a named waypoint/POI.
     * Looks up the name in PointOfInterestMemory. Returns null if not found.
     */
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
            .timeoutTicks(600)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.STUCK, FailureCode.NO_PATH)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        this.totalTicks++;

        // --- timeout ---
        if (this.totalTicks > EXECUTION_TIMEOUT_TICKS) {
            return SkillResult.failed("timeout reaching " + target.toShortString());
        }

        double distSq = companion.squaredDistanceTo(
                target.getX() + 0.5, target.getY(), target.getZ() + 0.5);

        // --- arrival ---
        if (distSq <= ARRIVAL_DISTANCE_SQ) {
            return SkillResult.success("arrived at " + target.toShortString());
        }

        // --- door maintenance (close behind) ---
        tickDoorClose(companion.getWorld());

        // --- ladder climbing ---
        tickLadder(companion);

        // --- door / fence-gate detection ahead ---
        tickDoorDetection(companion);

        // --- stuck detection ---
        if (companion.getPos().squaredDistanceTo(this.lastPos) < 0.01D) {
            this.stationaryTicks++;
        } else {
            this.stationaryTicks = 0;
            this.lastPos = companion.getPos();
        }

        // --- progressive stuck recovery ---
        if (this.stationaryTicks == STUCK_REROUTE_TICKS) {
            // phase 1: re-navigate at slightly higher speed
            companion.getNavigation().startMovingTo(
                    target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.08);
        } else if (this.stationaryTicks == STUCK_JUMP_TICKS) {
            // phase 2: jump + re-navigate
            companion.jump();
            companion.getNavigation().startMovingTo(
                    target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.12);
        } else if (this.stationaryTicks == STUCK_BREAK_TICKS) {
            // phase 3: break obstacle in front
            if (!tryBreakObstacleToward(companion, target)) {
                companion.getNavigation().startMovingTo(
                        target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.16);
            }
        } else if (this.stationaryTicks >= STUCK_SWEEP_TICKS) {
            // phase 4: sweep for a walkable position nearby, or re-path
            this.repathCount++;
            if (this.repathCount > MAX_REPATH_ATTEMPTS) {
                return SkillResult.failed("stuck after " + MAX_REPATH_ATTEMPTS + " retries");
            }
            if (!sweepToWalkable(companion)) {
                return SkillResult.failed("stuck, no walkable path found");
            }
            this.stationaryTicks = 0;
            this.lastPos = companion.getPos();
        }

        // --- normal navigation ---
        if (this.stationaryTicks == 0 || this.stationaryTicks % 10 == 0) {
            companion.getNavigation().startMovingTo(
                    target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.0);
        }

        return SkillResult.running("moving to " + target.toShortString()
                + " dist=" + Math.round(Math.sqrt(distSq)));
    }

    @Override
    public void cancel() {
        // nothing to clean up
    }

    // ──────────────── ladder climbing ────────────────

    private void tickLadder(CompanionEntity companion) {
        BlockState feetState = companion.getWorld().getBlockState(companion.getBlockPos());
        if (!(feetState.getBlock() instanceof LadderBlock)) {
            return;
        }
        boolean climbUp = target.getY() > companion.getY();
        double yVel = climbUp ? LADDER_CLIMB_SPEED : -LADDER_CLIMB_SPEED;
        companion.setVelocity(
                companion.getVelocity().x * 0.2,
                yVel,
                companion.getVelocity().z * 0.2);
    }

    // ──────────────── door / fence-gate detection ────────────────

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
                        } catch (Exception ignored) {}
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
            BlockPos other = state.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                    ? pos.up() : pos.down();
            BlockState otherState = world.getBlockState(other);
            if (otherState.getBlock() instanceof DoorBlock) {
                world.setBlockState(other, otherState.with(DoorBlock.OPEN, true));
            }
            this.openedDoorPos = pos;
            this.doorCloseCountdown = DOOR_CLOSE_DELAY;
        } catch (Exception ignored) {}
    }

    private void tickDoorClose(World world) {
        if (this.openedDoorPos == null) return;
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
                BlockPos other = state.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                        ? pos.up() : pos.down();
                BlockState otherState = world.getBlockState(other);
                if (otherState.getBlock() instanceof DoorBlock) {
                    world.setBlockState(other, otherState.with(DoorBlock.OPEN, false));
                }
            } else if (state.getBlock() instanceof FenceGateBlock) {
                try {
                    world.setBlockState(pos, state.with(FenceGateBlock.OPEN, false));
                } catch (Exception ignored) {}
            }
        } catch (Exception ignored) {}
    }

    // ──────────────── obstacle breaking ────────────────

    private boolean tryBreakObstacleToward(CompanionEntity companion, BlockPos targetPos) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return false;
        }
        Vec3d offset = new Vec3d(
                targetPos.getX() + 0.5 - companion.getX(),
                0.0,
                targetPos.getZ() + 0.5 - companion.getZ());
        if (offset.lengthSquared() < 0.25) return false;
        Vec3d normalized = offset.normalize();
        BlockPos feetPos = BlockPos.ofFloored(
                companion.getX() + normalized.x * 0.9,
                companion.getY(),
                companion.getZ() + normalized.z * 0.9);
        if (tryBreakBlock(companion, serverWorld, feetPos)) return true;
        return tryBreakBlock(companion, serverWorld, feetPos.up());
    }

    private boolean tryBreakBlock(CompanionEntity companion, ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.isAir() || !state.blocksMovement()
                || !state.getFluidState().isEmpty()
                || state.isOf(Blocks.BEDROCK)) {
            return false;
        }
        companion.swingHand(Hand.MAIN_HAND);
        return world.breakBlock(pos, false, companion);
    }

    // ──────────────── sweep for walkable position ────────────────

    private boolean sweepToWalkable(CompanionEntity companion) {
        BlockPos center = companion.getBlockPos();
        World world = companion.getWorld();
        for (BlockPos candidate : BlockPos.iterate(
                center.add(-3, -1, -3), center.add(3, 1, 3))) {
            BlockState feet = world.getBlockState(candidate);
            BlockState head = world.getBlockState(candidate.up());
            BlockState ground = world.getBlockState(candidate.down());
            if (!feet.blocksMovement() && !head.blocksMovement() && ground.blocksMovement()) {
                companion.getNavigation().startMovingTo(
                        candidate.getX() + 0.5, candidate.getY(), candidate.getZ() + 0.5, 1.16);
                return true;
            }
        }
        return false;
    }
}
