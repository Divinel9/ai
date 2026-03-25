package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import dev.aicompanion.mod.skill.ControlLane;
import dev.aicompanion.mod.skill.FailureCode;
import dev.aicompanion.mod.skill.InterruptPolicy;
import dev.aicompanion.mod.skill.Precondition;
import dev.aicompanion.mod.skill.SkillManifest;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.List;

/**
 * Patrols in a rectangular pattern around an anchor point.
 * Cycles through 4 waypoints at regular intervals.
 * Reports nearby hostiles detected during patrol.
 */
public final class PatrolSkill implements Skill {
    private static final double DEFAULT_RADIUS = 10.0D;
    private static final double WAYPOINT_REACH = 1.6D;
    private static final double RETURN_THRESHOLD = 1.35D;
    private static final double HOSTILE_SCAN_RANGE = 16.0D;
    private static final int WAYPOINT_HOLD_TICKS = 40;

    private final BlockPos anchor;
    private final double radius;
    private int waypointIndex;
    private int holdTicks;
    private int totalPatrols;

    public PatrolSkill(BlockPos anchor, double radius) {
        this.anchor = anchor != null ? anchor : BlockPos.ORIGIN;
        this.radius = radius > 0 ? radius : DEFAULT_RADIUS;
    }

    @Override
    public String name() { return "patrol"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("patrol")
            .controls(ControlLane.MOVE, ControlLane.LOOK)
            .timeoutTicks(Integer.MAX_VALUE)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.STUCK, FailureCode.NO_PATH)
            .build();
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed("not_server_world");
        }

        // Check if too far from patrol area — return to anchor
        if (!companion.getBlockPos().isWithinDistance(this.anchor, this.radius * RETURN_THRESHOLD)) {
            companion.getNavigation().startMovingTo(
                this.anchor.getX() + 0.5, this.anchor.getY(), this.anchor.getZ() + 0.5, 1.0);
            return SkillResult.running("returning to patrol area");
        }

        // Scan for hostiles
        List<HostileEntity> hostiles = serverWorld.getEntitiesByClass(
            HostileEntity.class,
            companion.getBoundingBox().expand(HOSTILE_SCAN_RANGE),
            HostileEntity::isAlive);
        if (!hostiles.isEmpty()) {
            HostileEntity nearest = hostiles.get(0);
            for (HostileEntity h : hostiles) {
                if (companion.squaredDistanceTo(h) < companion.squaredDistanceTo(nearest)) {
                    nearest = h;
                }
            }
            return SkillResult.running("patrol:hostile_detected " + nearest.getType().getName().getString()
                + " at " + nearest.getBlockPos().getX() + "," + nearest.getBlockPos().getZ()
                + " (" + hostiles.size() + " total)");
        }

        BlockPos waypoint = waypointFor(this.waypointIndex);
        if (companion.getBlockPos().isWithinDistance(waypoint, WAYPOINT_REACH)) {
            this.holdTicks++;
            companion.getNavigation().stop();
            // Look around at waypoint
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner != null) {
                companion.getLookControl().lookAt(owner, 20.0F, (float) companion.getMaxLookPitchChange());
            }
            if (this.holdTicks >= WAYPOINT_HOLD_TICKS) {
                this.holdTicks = 0;
                this.waypointIndex = (this.waypointIndex + 1) % 4;
                if (this.waypointIndex == 0) this.totalPatrols++;
            }
            return SkillResult.running("patrol:holding wp" + this.waypointIndex + " (lap " + this.totalPatrols + ")");
        }

        companion.getNavigation().startMovingTo(
            waypoint.getX() + 0.5, waypoint.getY(), waypoint.getZ() + 0.5, 1.0);
        return SkillResult.running("patrol:moving to wp" + this.waypointIndex + " (lap " + this.totalPatrols + ")");
    }

    @Override
    public void cancel() {
        this.holdTicks = 0;
    }

    private BlockPos waypointFor(int index) {
        int offset = Math.max(2, (int) Math.round(Math.min(6.0, this.radius * 0.6)));
        return switch (index) {
            case 0 -> this.anchor.add(offset, 0, 0);
            case 1 -> this.anchor.add(0, 0, offset);
            case 2 -> this.anchor.add(-offset, 0, 0);
            default -> this.anchor.add(0, 0, -offset);
        };
    }
}
