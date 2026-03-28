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
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.LightType;

import java.util.Comparator;
import java.util.List;

/**
 * Guards a fixed position. Stays at the anchor, scans for hostiles,
 * engages nearby threats, then returns to post after dealing with them.
 * Includes base security scanning (from BaseSecurityScanner).
 */
public final class GuardAreaSkill implements Skill {
    private static final double DEFAULT_RADIUS = 8.0D;
    private static final double HOSTILE_SCAN_RANGE = 16.0D;
    private static final double ENGAGE_RANGE_SQ = 4.0D;
    private static final double ATTACK_REACH_SQ = 6.25D;
    private static final int ATTACK_COOLDOWN_TICKS = 15;
    private static final int SECURITY_SCAN_INTERVAL = 400;
    private static final int SECURITY_LIGHT_THRESHOLD = 7;

    private BlockPos anchor;
    private double radius;
    private HostileEntity engageTarget;
    private int attackCooldown;
    private int securityScanCooldown;
    private int lastDarkSpots;
    private int lastSpawnableSpots;
    private int tickCount;

    public GuardAreaSkill(BlockPos anchor, double radius) {
        this.anchor = anchor != null ? anchor : BlockPos.ORIGIN;
        this.radius = radius > 0 ? radius : DEFAULT_RADIUS;
    }

    @Override
    public String name() { return "guard_area"; }

    @Override
    public SkillManifest manifest() {
        return SkillManifest.builder("guard_area")
            .controls(ControlLane.MOVE, ControlLane.LOOK, ControlLane.HAND)
            .timeoutTicks(Integer.MAX_VALUE)
            .preconditions(Precondition.lifecycleReady())
            .knownFailures(FailureCode.STUCK)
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

        this.tickCount++;
        if (this.attackCooldown > 0) this.attackCooldown--;

        // If currently engaging a target
        if (this.engageTarget != null) {
            if (!this.engageTarget.isAlive()) {
                String killed = this.engageTarget.getType().getName().getString();
                this.engageTarget = null;
                // Return to post
                companion.getNavigation().startMovingTo(
                    anchor.getX() + 0.5, anchor.getY(), anchor.getZ() + 0.5, 1.0);
                return SkillResult.running("guard:killed " + killed + ", returning to post", 0.45f + 0.05f * (this.tickCount % 10));
            }

            double distToTarget = companion.squaredDistanceTo(this.engageTarget);
            // Don't chase too far from anchor
            if (!this.engageTarget.getBlockPos().isWithinDistance(this.anchor, this.radius * 2)) {
                this.engageTarget = null;
                companion.getNavigation().startMovingTo(
                    anchor.getX() + 0.5, anchor.getY(), anchor.getZ() + 0.5, 1.0);
                return SkillResult.running("guard:target left zone, returning", 0.45f + 0.05f * (this.tickCount % 10));
            }

            if (distToTarget <= ATTACK_REACH_SQ && this.attackCooldown <= 0) {
                companion.swingHand(Hand.MAIN_HAND);
                companion.tryAttack(serverWorld, this.engageTarget);
                this.attackCooldown = ATTACK_COOLDOWN_TICKS;
                return SkillResult.running("guard:attacking " + this.engageTarget.getType().getName().getString(), 0.45f + 0.05f * (this.tickCount % 10));
            }

            companion.getNavigation().startMovingTo(
                this.engageTarget.getX(), this.engageTarget.getY(), this.engageTarget.getZ(), 1.2);
            return SkillResult.running("guard:chasing " + this.engageTarget.getType().getName().getString(), 0.45f + 0.05f * (this.tickCount % 10));
        }

        // Not engaging: scan for threats
        List<HostileEntity> hostiles = serverWorld.getEntitiesByClass(
            HostileEntity.class,
            companion.getBoundingBox().expand(HOSTILE_SCAN_RANGE),
            h -> h.isAlive() && h.getBlockPos().isWithinDistance(this.anchor, this.radius * 1.5));

        if (!hostiles.isEmpty()) {
            this.engageTarget = hostiles.stream()
                .min(Comparator.comparingDouble(companion::squaredDistanceTo))
                .orElse(null);
            if (this.engageTarget != null) {
                return SkillResult.running("guard:engaging " + this.engageTarget.getType().getName().getString(), 0.45f + 0.05f * (this.tickCount % 10));
            }
        }

        // No threats — hold position at anchor
        if (!companion.getBlockPos().isWithinDistance(this.anchor, 2.0)) {
            companion.getNavigation().startMovingTo(
                anchor.getX() + 0.5, anchor.getY(), anchor.getZ() + 0.5, 1.0);
            return SkillResult.running("guard:returning to post", 0.45f + 0.05f * (this.tickCount % 10));
        }

        companion.getNavigation().stop();

        // Periodic base security scan (from BaseSecurityScanner)
        if (this.securityScanCooldown <= 0) {
            this.securityScanCooldown = SECURITY_SCAN_INTERVAL;
            scanBaseSecurity(serverWorld);
        } else {
            this.securityScanCooldown--;
        }

        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner != null) {
            companion.getLookControl().lookAt(owner, 20.0F, (float) companion.getMaxLookPitchChange());
        }

        String status = "guard:holding position";
        if (this.lastDarkSpots > 0 || this.lastSpawnableSpots > 0) {
            status += " [security:dark=" + this.lastDarkSpots + ",spawnable=" + this.lastSpawnableSpots + "]";
        }
        return SkillResult.running(status, 0.45f + 0.05f * (this.tickCount % 10));
    }

    @Override
    public void cancel() {
        this.anchor = null;
        this.engageTarget = null;
        this.attackCooldown = 0;
        this.securityScanCooldown = 0;
        this.lastDarkSpots = 0;
        this.lastSpawnableSpots = 0;
        this.tickCount = 0;
    }

    /**
     * Scan the guarded area for security vulnerabilities (from BaseSecurityScanner).
     */
    private void scanBaseSecurity(ServerWorld world) {
        int scanRadius = (int) Math.min(this.radius, 24);
        int darkSpots = 0;
        int spawnableSpots = 0;
        for (int x = -scanRadius; x <= scanRadius; x++) {
            for (int y = -2; y <= 4; y++) {
                for (int z = -scanRadius; z <= scanRadius; z++) {
                    BlockPos pos = this.anchor.add(x, y, z);
                    if (!world.getBlockState(pos).isAir()) continue;
                    if (world.getLightLevel(LightType.BLOCK, pos) < SECURITY_LIGHT_THRESHOLD) {
                        darkSpots++;
                        var floor = world.getBlockState(pos.down());
                        if (!floor.isAir() && !floor.isOf(Blocks.WATER) && !floor.isOf(Blocks.LAVA)) {
                            spawnableSpots++;
                        }
                    }
                }
            }
        }
        this.lastDarkSpots = darkSpots;
        this.lastSpawnableSpots = spawnableSpots;
    }

    // ═══════════════════════════════════════════════════════════════════════
    // Pen protection awareness (ported from AnimalAlertSystem)
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * Count hostile entities near a pen center position.
     * Useful for detecting threats to animal pens during guard duty.
     * (Ported from AnimalAlertSystem.checkHostileNearPen)
     */
    public static int countHostilesNearPen(BlockPos penCenter, int penRadius, ServerWorld world) {
        if (penCenter == null || world == null) return 0;
        int normalizedRadius = Math.max(0, penRadius);
        return world.getEntitiesByClass(
            HostileEntity.class,
            new Box(penCenter).expand(normalizedRadius),
            entity -> entity != null && entity.isAlive()
        ).size();
    }

    /**
     * Determine the alert level based on animal population change and hostile presence.
     * Returns "critical", "warning", or "none".
     */
    public static String getAlertLevel(int populationDrop, boolean hostileNearby) {
        if (hostileNearby || Math.max(0, populationDrop) >= 2) return "critical";
        if (Math.max(0, populationDrop) >= 1) return "warning";
        return "none";
    }

    /**
     * Check whether emergency action (immediate combat) should be taken.
     */
    public static boolean shouldEmergencyAction(String alertLevel) {
        return "critical".equalsIgnoreCase(alertLevel);
    }
}
