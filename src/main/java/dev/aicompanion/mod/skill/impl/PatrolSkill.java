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
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * Patrols in a rectangular pattern around an anchor point.
 * Cycles through 4 waypoints at regular intervals.
 * Reports nearby hostiles detected during patrol.
 */
public final class PatrolSkill implements Skill {
    private static final double DEFAULT_RADIUS = 10.0D;
    private static final double WAYPOINT_REACH = 2.5D;
    private static final double RETURN_THRESHOLD = 2.0D;
    private static final double HOSTILE_SCAN_RANGE = 16.0D;
    private static final int WAYPOINT_HOLD_TICKS = 15; // brief pause at each waypoint
    private static final int WAYPOINT_COUNT = 8; // octagonal patrol for smoother circuit
    private static final int STUCK_THRESHOLD_TICKS = 80;

    private BlockPos anchor;
    private double radius;
    private int waypointIndex;
    private int holdTicks;
    private int totalPatrols;
    private int movingTicks; // track how long we've been moving toward current waypoint
    private Vec3d lastPos;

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
    public SkillResult tick(CompanionEntity companion, SkillContext ctx) {
        // Override anchor/radius from context if provided
        if (ctx != null && ctx.args() != null) {
            JsonObject args = ctx.args();
            if (args.has("x") && args.has("y") && args.has("z")) {
                this.anchor = new BlockPos(
                    args.get("x").getAsInt(), args.get("y").getAsInt(), args.get("z").getAsInt());
            } else if (this.anchor.equals(BlockPos.ORIGIN) && ctx.targetPos() != null) {
                this.anchor = ctx.targetPos().toImmutable();
            }
            if (args.has("radius")) {
                this.radius = args.get("radius").getAsDouble();
            }
        }
        // If anchor is still ORIGIN, use companion's current position
        if (this.anchor.equals(BlockPos.ORIGIN)) {
            this.anchor = companion.getBlockPos().toImmutable();
        }
        return tick(companion);
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed(FailureCode.PRECONDITION_FAILED, "not_server_world", false);
        }

        // If anchor is still ORIGIN (no-ctx path), use companion's current position
        if (this.anchor.equals(BlockPos.ORIGIN)) {
            this.anchor = companion.getBlockPos().toImmutable();
        }

        // Check if too far from patrol area — return to anchor
        if (!companion.getBlockPos().isWithinDistance(this.anchor, this.radius * RETURN_THRESHOLD)) {
            companion.getNavigation().startMovingTo(
                this.anchor.getX() + 0.5, this.anchor.getY(), this.anchor.getZ() + 0.5, 1.0);
            return SkillResult.running("returning to patrol area", (float) this.waypointIndex / WAYPOINT_COUNT);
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
                + " (" + hostiles.size() + " total)", (float) this.waypointIndex / WAYPOINT_COUNT);
        }

        BlockPos waypoint = waypointFor(this.waypointIndex);
        if (companion.getBlockPos().isWithinDistance(waypoint, WAYPOINT_REACH)) {
            // Arrived at waypoint — hold briefly
            this.holdTicks++;
            this.movingTicks = 0;
            companion.getNavigation().stop();
            // Look around while holding at waypoint
            float lookYaw = (this.waypointIndex * (360.0f / WAYPOINT_COUNT)) + (this.holdTicks * 12.0f);
            float lookRad = lookYaw * ((float) Math.PI / 180.0f);
            double lx = companion.getX() + MathHelper.sin(lookRad) * 5.0;
            double lz = companion.getZ() + MathHelper.cos(lookRad) * 5.0;
            companion.getLookControl().lookAt(lx, companion.getEyeY(), lz);

            if (this.holdTicks >= WAYPOINT_HOLD_TICKS) {
                this.holdTicks = 0;
                this.waypointIndex = (this.waypointIndex + 1) % WAYPOINT_COUNT;
                if (this.waypointIndex == 0) this.totalPatrols++;
            }
            return SkillResult.running("patrol:holding wp" + this.waypointIndex
                + "/" + WAYPOINT_COUNT + " (lap " + this.totalPatrols + ")", (float) this.waypointIndex / WAYPOINT_COUNT);
        }

        // Stuck detection while moving toward waypoint
        this.movingTicks++;
        Vec3d currentPos = companion.getPos();
        if (this.lastPos != null && this.movingTicks > STUCK_THRESHOLD_TICKS) {
            if (currentPos.squaredDistanceTo(this.lastPos) < 1.0) {
                // Skip this waypoint, move to next
                this.movingTicks = 0;
                this.waypointIndex = (this.waypointIndex + 1) % WAYPOINT_COUNT;
                if (this.waypointIndex == 0) this.totalPatrols++;
            }
        }
        if (this.movingTicks % 20 == 0) {
            this.lastPos = currentPos;
        }

        companion.getNavigation().startMovingTo(
            waypoint.getX() + 0.5, waypoint.getY(), waypoint.getZ() + 0.5, 1.0);
        return SkillResult.running("patrol:moving to wp" + this.waypointIndex
            + "/" + WAYPOINT_COUNT + " (lap " + this.totalPatrols + ")", (float) this.waypointIndex / WAYPOINT_COUNT);
    }

    @Override
    public void cancel() {
        this.anchor = null;
        this.radius = 0;
        this.waypointIndex = 0;
        this.totalPatrols = 0;
        this.holdTicks = 0;
        this.movingTicks = 0;
        this.lastPos = null;
    }

    /**
     * Generate waypoints in a circular pattern around anchor using the full radius.
     * WAYPOINT_COUNT points evenly spaced around the circle.
     */
    private BlockPos waypointFor(int index) {
        double angle = (2.0 * Math.PI * index) / WAYPOINT_COUNT;
        int dx = (int) Math.round(Math.cos(angle) * this.radius);
        int dz = (int) Math.round(Math.sin(angle) * this.radius);
        return this.anchor.add(dx, 0, dz);
    }
}
