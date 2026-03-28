package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillContext;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import dev.aicompanion.mod.memory.MemorySystem;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

/**
 * Finds a nearby bed, checks if it is nighttime and safe, then sleeps.
 * Fails if no bed is found, bed is occupied, or it is daytime.
 */
public final class SleepSkill implements Skill {
    private static final int SCAN_RADIUS = 16;
    private static final int SCAN_HEIGHT = 4;
    private static final double REACH_SQ = 6.25D;
    private static final long SLEEP_TIME = 12542L;
    private static final int SAFETY_RADIUS = 16;
    private static final int SLEEP_DURATION_TICKS = 100;
    private static final int SESSION_TIMEOUT = 600;

    private BlockPos bedPos;
    private State state = State.FIND_BED;
    private int sleepTicks;
    private int ticksElapsed;

    private enum State {
        FIND_BED, APPROACH, SLEEP
    }

    @Override
    public String name() { return "sleep"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("sleep")
            .controls(ControlLane.MOVE)
            .timeoutTicks(600)
            .preconditions(Precondition.lifecycleReady())
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        // V2 path: if ctx has a target position for the bed, use it
        if (ctx != null && ctx.hasTargetPos() && this.bedPos == null && this.state == State.FIND_BED) {
            this.bedPos = ctx.targetPos();
            this.state = State.APPROACH;
        }
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        this.ticksElapsed++;
        if (this.ticksElapsed > SESSION_TIMEOUT) {
            return SkillResult.failed(FailureCode.TIMEOUT, "sleep_timeout", true);
        }

        return switch (this.state) {
            case FIND_BED -> {
                this.bedPos = findBed(companion, serverWorld);
                if (this.bedPos == null) {
                    yield SkillResult.failed(FailureCode.TARGET_GONE, "no_bed_found", true);
                }
                this.state = State.APPROACH;
                yield SkillResult.running("found bed", 0.05f);
            }
            case APPROACH -> {
                double distSq = companion.squaredDistanceTo(
                    bedPos.getX() + 0.5, bedPos.getY(), bedPos.getZ() + 0.5);
                if (distSq > REACH_SQ) {
                    companion.getNavigation().startMovingTo(
                        bedPos.getX() + 0.5, bedPos.getY(), bedPos.getZ() + 0.5, 1.0);
                    yield SkillResult.running("moving to bed", 0.1f);
                }
                companion.getNavigation().stop();
                this.state = State.SLEEP;
                yield SkillResult.running("at bed", 0.15f);
            }
            case SLEEP -> {
                // Validate bed still exists and is not occupied
                BlockState bedState = serverWorld.getBlockState(bedPos);
                if (!(bedState.getBlock() instanceof BedBlock)) {
                    yield SkillResult.failed(FailureCode.TARGET_GONE, "bed_destroyed", true);
                }
                if (bedState.contains(Properties.OCCUPIED) && bedState.get(Properties.OCCUPIED)) {
                    yield SkillResult.failed(FailureCode.BUSY, "bed_occupied", true);
                }

                // Check nighttime
                long timeOfDay = serverWorld.getTimeOfDay() % 24000L;
                if (timeOfDay < SLEEP_TIME && timeOfDay > 0) {
                    yield SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_nighttime (time=" + timeOfDay + ")", false);
                }

                // Check safety: no hostiles nearby
                int hostiles = serverWorld.getEntitiesByClass(
                    HostileEntity.class,
                    companion.getBoundingBox().expand(SAFETY_RADIUS),
                    HostileEntity::isAlive
                ).size();
                if (hostiles > 0) {
                    yield SkillResult.failed(FailureCode.PRECONDITION_FAILED, "hostiles_nearby (" + hostiles + ")", true);
                }

                // Sleep animation: lie down (SLEEPING pose), face bed, stop moving
                this.sleepTicks++;
                companion.getNavigation().stop();
                companion.setVelocity(0, companion.getVelocity().y, 0);

                if (this.sleepTicks == 1) {
                    // Face the bed and lie down
                    companion.getLookControl().lookAt(
                        bedPos.getX() + 0.5, bedPos.getY() + 0.5, bedPos.getZ() + 0.5);
                    companion.setPose(EntityPose.SLEEPING);
                }

                if (this.sleepTicks >= SLEEP_DURATION_TICKS) {
                    // Wake up: restore standing pose and heal
                    companion.setPose(EntityPose.STANDING);
                    companion.heal(2.0F);
                    yield SkillResult.success("slept in bed, rested");
                }
                yield SkillResult.running("sleeping " + this.sleepTicks + "/" + SLEEP_DURATION_TICKS, (float) this.sleepTicks / SLEEP_DURATION_TICKS);
            }
        };
    }

    @Override
    public void cancel() {
        this.bedPos = null;
        this.state = State.FIND_BED;
        this.sleepTicks = 0;
        this.ticksElapsed = 0;
    }

    private BlockPos findBed(CompanionEntity companion, ServerWorld world) {
        // 1) Check POI memory for remembered bed locations
        MemorySystem memory = companion.getMemorySystem();
        if (memory != null) {
            var pois = memory.findPointsOfInterest("bed");
            if (pois == null) pois = java.util.Collections.emptyList();
            for (var poi : pois) {
                BlockPos poiPos = poi.position();
                if (poiPos != null && poiPos.isWithinDistance(companion.getBlockPos(), SCAN_RADIUS * 2)) {
                    BlockState bs = world.getBlockState(poiPos);
                    if (bs.getBlock() instanceof BedBlock) {
                        if (bs.contains(Properties.OCCUPIED) && bs.get(Properties.OCCUPIED)) continue;
                        return poiPos;
                    }
                }
            }
        }

        // 2) Direct scan for nearby beds
        BlockPos center = companion.getBlockPos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(
                center.add(-SCAN_RADIUS, -SCAN_HEIGHT, -SCAN_RADIUS),
                center.add(SCAN_RADIUS, SCAN_HEIGHT, SCAN_RADIUS))) {
            BlockState bs = world.getBlockState(pos);
            if (bs.getBlock() instanceof BedBlock) {
                if (bs.contains(Properties.OCCUPIED) && bs.get(Properties.OCCUPIED)) continue;
                double dist = center.getSquaredDistance(pos);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = pos.toImmutable();
                }
            }
        }

        // 3) Remember found bed in POI memory
        if (best != null && memory != null) {
            memory.rememberPointOfInterest("bed", "bed", best, world.getTime());
        }

        return best;
    }
}
