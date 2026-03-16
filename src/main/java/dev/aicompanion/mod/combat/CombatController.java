package dev.aicompanion.mod.combat;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.behavior.AggressionLevel;
import dev.aicompanion.mod.behavior.AutonomyLevel;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.WitchEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class CombatController {
    private static final double SCAN_RANGE = CombatTargeting.NEARBY_TARGET_RANGE;
    private static final double ATTACK_REACH = 3.5D;
    private static final double THREAT_SPACING_BUFFER = 0.75D;
    private static final double CLOSE_REENGAGE_RANGE = 4.25D;
    private static final double CLOSE_REPOSITION_RANGE = 5.25D;
    private static final double CLOSE_VERTICAL_REPOSITION_RANGE = 6.0D;
    private static final double CLOSE_REPOSITION_OFFSET = 1.75D;
    private static final double MAX_VERTICAL_REPOSITION_DELTA = 2.6D;
    private static final int MANUAL_ATTACK_COOLDOWN_TICKS = 12;
    private static final int RECENT_SWING_FAILURE_TICKS = 40;
    private static final int RECENT_NAVIGATION_PRESSURE_TICKS = 40;
    private static final int RECENT_VERIFIED_HIT_RESET_TICKS = 24;
    private static final int CREEPER_VERIFIED_HIT_RESET_TICKS = 10;
    private static final int RANGED_VERIFIED_HIT_RESET_TICKS = 20;
    private static final int CLOSE_REPOSITION_COOLDOWN_TICKS = 10;
    private static final int CLOSE_OBSTRUCTION_REPOSITION_TICKS = 4;
    private static final int NO_TARGET_ABORT_TICKS = 20;
    private static final int LOST_TARGET_PURSUIT_ABORT_TICKS = 60;
    private static final int UNREACHABLE_ABORT_TICKS = 30;

    private long lastRetreatTick;
    private long disengageUntilTick;
    private UUID lastTargetUuid;
    private String lastTargetTypeKey = "";
    private float lastObservedTargetHealth = Float.NaN;
    private int noTargetTicks;
    private int unreachableTicks;
    private long lastManualAttackTick;
    private long lastSwingFailureTick;
    private long lastNavigationPressureTick;
    private long lastVerifiedHitTick;
    private long lastCloseRepositionTick;

    public void tick(CompanionEntity companion) {
        if (companion.isInFirstContactSequence()) {
            return;
        }

        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) {
            clearTracking(companion);
            return;
        }

        if (companion.getWorld().getTime() < this.disengageUntilTick
            && companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.COMBAT_SUPPORT) {
            companion.setTarget(null);
            return;
        }

        if (shouldRetreat(companion, owner)) {
            retreat(companion, owner);
            return;
        }

        MobEntity currentTarget = companion.getTarget() instanceof MobEntity hostile && isCombatThreat(hostile) ? hostile : null;
        MobEntity target = selectTarget(companion, owner);
        if (target == null) {
            handleMissingTarget(companion, currentTarget);
            return;
        }

        this.noTargetTicks = 0;
        verifyTargetProgress(companion, target);

        companion.setTarget(target);
        companion.getNavigation().startMovingTo(target, attackSpeed(companion));
        if (!target.getUuid().equals(this.lastTargetUuid)) {
            this.lastTargetUuid = target.getUuid();
            this.lastTargetTypeKey = hostileTypeKey(target);
            this.lastObservedTargetHealth = target.getHealth();
            this.unreachableTicks = 0;
            companion.getBehaviorSettings().setLastWorkCycleSummary("combat:engage");
            AiCompanionMod.LOGGER.info(
                "Combat dispatch: target={} distance={} aggression={}",
                target.getType().getName().getString(),
                companion.distanceTo(target),
                companion.getBehaviorSettings().getAggression().name()
            );
        }

        if (target.distanceTo(companion) > ATTACK_REACH && !companion.getNavigation().isFollowingPath()) {
            this.unreachableTicks++;
            if (shouldAbortForUnreachableTarget(this.unreachableTicks)) {
                abortExplicitCombat(companion, target.getBlockPos(), "Could not reach combat target " + target.getType().getName().getString());
                return;
            }
        } else {
            this.unreachableTicks = 0;
        }

        attemptThreatAwareSpacing(companion, owner, target);
        attemptCloseRangeReposition(companion, owner, target);
        attemptVerticalReposition(companion, owner, target);
        attemptCloseRangeReengage(companion, target);
        this.lastObservedTargetHealth = target.getHealth();
    }

    private void handleMissingTarget(CompanionEntity companion, MobEntity currentTarget) {
        if (currentTarget != null && !currentTarget.isAlive()) {
            companion.setTarget(null);
            String summary = "Won a nearby combat engagement against " + currentTarget.getType().getName().getString();
            companion.getMemorySystem().recordActionOutcome(
                "combat_support",
                true,
                companion.getWorld().getTime(),
                currentTarget.getBlockPos(),
                summary
            );
            recordTypedCombatOutcome(companion, hostileTypeKey(currentTarget), true, currentTarget.getBlockPos());
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                true,
                summary,
                combatOutcomeKind("kill", summary),
                companion.getWorld().getTime()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("combat:kill");
            finishExplicitCombat(companion);
            AiCompanionMod.LOGGER.info("Combat result: target defeated uuid={}", currentTarget.getUuid());
            return;
        }

        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) {
            clearTracking(companion);
            return;
        }

        if (companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.COMBAT_SUPPORT) {
            MobEntity pursuitTarget = resolveExplicitPursuitTarget(companion, owner, currentTarget);
            if (pursuitTarget != null) {
                continueExplicitPursuit(companion, owner, pursuitTarget);
                return;
            }
            this.noTargetTicks++;
            companion.getBehaviorSettings().setLastWorkCycleSummary("combat:search");
            if (shouldAbortForMissingTarget(this.noTargetTicks)) {
                String requestedTarget = companion.getBehaviorSettings().getRequestedCombatTarget();
                String summary = requestedTarget == null || requestedTarget.isBlank() || "hostile".equals(requestedTarget)
                    ? "No nearby hostile remained for combat support"
                    : "No reachable hostile matched combat target " + requestedTarget;
                abortExplicitCombat(companion, companion.getBlockPos(), summary);
                return;
            }
        } else {
            this.noTargetTicks = 0;
        }

        this.lastTargetUuid = null;
        this.lastTargetTypeKey = "";
        this.lastObservedTargetHealth = Float.NaN;
        this.unreachableTicks = 0;
    }

    private MobEntity resolveExplicitPursuitTarget(CompanionEntity companion, ServerPlayerEntity owner, MobEntity currentTarget) {
        if (canContinueExplicitPursuit(companion, owner, currentTarget)) {
            return currentTarget;
        }
        if (!(companion.getWorld() instanceof ServerWorld serverWorld) || this.lastTargetUuid == null) {
            return null;
        }
        return serverWorld.getEntity(this.lastTargetUuid) instanceof MobEntity tracked && canContinueExplicitPursuit(companion, owner, tracked)
            ? tracked
            : null;
    }

    private void continueExplicitPursuit(CompanionEntity companion, ServerPlayerEntity owner, MobEntity pursuitTarget) {
        this.noTargetTicks++;
        companion.setTarget(pursuitTarget);
        companion.getNavigation().startMovingTo(pursuitTarget, attackSpeed(companion));
        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:pursuit");
        this.lastTargetUuid = pursuitTarget.getUuid();
        this.lastTargetTypeKey = hostileTypeKey(pursuitTarget);
        this.lastObservedTargetHealth = pursuitTarget.getHealth();
        if (pursuitTarget.distanceTo(companion) > ATTACK_REACH && !companion.getNavigation().isFollowingPath()) {
            this.unreachableTicks++;
        } else {
            this.unreachableTicks = 0;
        }
        if (shouldAbortForUnreachableTarget(this.unreachableTicks) || shouldAbortForLostPursuit(this.noTargetTicks)) {
            abortExplicitCombat(
                companion,
                pursuitTarget.getBlockPos(),
                "Lost combat target " + pursuitTarget.getType().getName().getString() + " before re-engaging"
            );
            return;
        }
        double pursuitRange = CombatTargeting.pursuitRange(companion.getBehaviorSettings().isRequestedCombatNearbyOnly());
        if (pursuitTarget.squaredDistanceTo(owner) > pursuitRange * pursuitRange * 1.5D) {
            abortExplicitCombat(
                companion,
                pursuitTarget.getBlockPos(),
                "Combat target " + pursuitTarget.getType().getName().getString() + " moved too far from the player"
            );
        }
    }

    private void verifyTargetProgress(CompanionEntity companion, MobEntity target) {
        if (!target.getUuid().equals(this.lastTargetUuid) || Float.isNaN(this.lastObservedTargetHealth)) {
            return;
        }
        if (target.getHealth() < this.lastObservedTargetHealth - 0.5F) {
            this.lastVerifiedHitTick = companion.getWorld().getTime();
            this.lastSwingFailureTick = 0L;
            this.lastNavigationPressureTick = 0L;
            companion.getBehaviorSettings().setLastWorkCycleSummary("combat:hit");
            companion.getMemorySystem().record(
                MemoryEventType.OBSERVATION,
                "Verified combat hit on " + target.getType().getName().getString(),
                3,
                companion.getWorld().getTime(),
                target.getBlockPos()
            );
        }
    }

    private void attemptThreatAwareSpacing(CompanionEntity companion, ServerPlayerEntity owner, MobEntity target) {
        double desiredDistance = desiredEngagementDistance(companion, owner, target);
        if (!shouldAttemptThreatAwareSpacing(
            target.distanceTo(companion),
            desiredDistance,
            companion.canSee(target)
        )) {
            return;
        }
        Vec3d spacingPoint = chooseThreatAwareSpacingPoint(companion, owner, target, desiredDistance);
        if (spacingPoint == null) {
            return;
        }
        companion.getNavigation().startMovingTo(spacingPoint.x, spacingPoint.y, spacingPoint.z, Math.max(1.12D, attackSpeed(companion)));
        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:spacing");
    }

    private void attemptCloseRangeReengage(CompanionEntity companion, MobEntity target) {
        if (!shouldAttemptCloseRangeReengage(
            companion.distanceTo(target),
            companion.canSee(target),
            companion.getWorld().getTime() - this.lastManualAttackTick
        )) {
            return;
        }
        companion.getLookControl().lookAt(target, 30.0F, 30.0F);
        if (companion.distanceTo(target) > ATTACK_REACH) {
            companion.getNavigation().startMovingTo(target, Math.max(1.2D, attackSpeed(companion)));
            return;
        }
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }
        companion.swingHand(Hand.MAIN_HAND);
        if (companion.tryAttack(serverWorld, target)) {
            this.lastManualAttackTick = companion.getWorld().getTime();
            this.lastSwingFailureTick = 0L;
            companion.getBehaviorSettings().setLastWorkCycleSummary("combat:pressure");
        } else {
            this.lastSwingFailureTick = companion.getWorld().getTime();
        }
    }

    private void attemptCloseRangeReposition(CompanionEntity companion, ServerPlayerEntity owner, MobEntity target) {
        if (!shouldAttemptCloseRangeReposition(
            companion.distanceTo(target),
            companion.canSee(target),
            this.unreachableTicks,
            companion.getWorld().getTime() - this.lastCloseRepositionTick
        )) {
            return;
        }
        Vec3d reposition = chooseCloseRepositionPoint(companion, owner, target);
        if (reposition == null) {
            return;
        }
        companion.getNavigation().startMovingTo(reposition.x, reposition.y, reposition.z, Math.max(1.15D, attackSpeed(companion)));
        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:reposition");
        this.lastNavigationPressureTick = companion.getWorld().getTime();
        this.lastCloseRepositionTick = companion.getWorld().getTime();
    }

    private void attemptVerticalReposition(CompanionEntity companion, ServerPlayerEntity owner, MobEntity target) {
        double verticalDelta = target.getY() - companion.getY();
        if (!shouldAttemptVerticalReposition(
            companion.distanceTo(target),
            companion.canSee(target),
            verticalDelta,
            this.unreachableTicks,
            companion.getWorld().getTime() - this.lastCloseRepositionTick
        )) {
            return;
        }
        Vec3d reposition = chooseVerticalRepositionPoint(companion, owner, target, verticalDelta);
        if (reposition == null) {
            return;
        }
        companion.getNavigation().startMovingTo(reposition.x, reposition.y, reposition.z, Math.max(1.18D, attackSpeed(companion)));
        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:vertical-reposition");
        this.lastNavigationPressureTick = companion.getWorld().getTime();
        this.lastCloseRepositionTick = companion.getWorld().getTime();
    }

    private Vec3d chooseCloseRepositionPoint(CompanionEntity companion, ServerPlayerEntity owner, MobEntity target) {
        Vec3d toTarget = target.getPos().subtract(companion.getPos());
        Vec3d horizontal = new Vec3d(toTarget.x, 0.0D, toTarget.z);
        if (horizontal.lengthSquared() < 0.0001D) {
            horizontal = new Vec3d(1.0D, 0.0D, 0.0D);
        }
        Vec3d forward = horizontal.normalize();
        Vec3d lateral = new Vec3d(-forward.z, 0.0D, forward.x);
        Vec3d anchor = target.getPos().subtract(forward.multiply(Math.max(1.2D, ATTACK_REACH - 0.4D)));
        Vec3d[] candidates = new Vec3d[] {
            anchor.add(lateral.multiply(CLOSE_REPOSITION_OFFSET)),
            anchor.subtract(lateral.multiply(CLOSE_REPOSITION_OFFSET)),
            anchor
        };
        Vec3d best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (Vec3d candidate : candidates) {
            if (!isWalkableCombatStandPoint(companion, BlockPos.ofFloored(candidate))) {
                continue;
            }
            double score = scoreCloseRepositionCandidate(candidate, target.getPos(), owner.getPos());
            if (score > bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        return best;
    }

    private Vec3d chooseVerticalRepositionPoint(CompanionEntity companion, ServerPlayerEntity owner, MobEntity target, double verticalDelta) {
        Vec3d toTarget = target.getPos().subtract(companion.getPos());
        Vec3d horizontal = new Vec3d(toTarget.x, 0.0D, toTarget.z);
        if (horizontal.lengthSquared() < 0.0001D) {
            horizontal = new Vec3d(1.0D, 0.0D, 0.0D);
        }
        Vec3d forward = horizontal.normalize();
        Vec3d lateral = new Vec3d(-forward.z, 0.0D, forward.x);
        double standY = verticalDelta > 0.0D ? target.getBlockY() - 1.0D : target.getBlockY();
        Vec3d anchor = new Vec3d(target.getX(), standY, target.getZ()).subtract(forward.multiply(Math.max(1.15D, ATTACK_REACH - 0.6D)));
        Vec3d[] candidates = new Vec3d[] {
            anchor.add(lateral.multiply(CLOSE_REPOSITION_OFFSET)),
            anchor.subtract(lateral.multiply(CLOSE_REPOSITION_OFFSET)),
            anchor,
            new Vec3d(target.getX(), standY, target.getZ())
        };
        Vec3d best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (Vec3d candidate : candidates) {
            if (!isWalkableCombatStandPoint(companion, BlockPos.ofFloored(candidate))) {
                continue;
            }
            double score = scoreVerticalRepositionCandidate(candidate, target.getPos(), owner.getPos(), verticalDelta);
            if (score > bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        return best;
    }

    private Vec3d chooseThreatAwareSpacingPoint(CompanionEntity companion, ServerPlayerEntity owner, MobEntity target, double desiredDistance) {
        Vec3d away = companion.getPos().subtract(target.getPos());
        Vec3d horizontal = new Vec3d(away.x, 0.0D, away.z);
        if (horizontal.lengthSquared() < 0.0001D) {
            horizontal = companion.getPos().subtract(owner.getPos());
        }
        if (horizontal.lengthSquared() < 0.0001D) {
            horizontal = new Vec3d(1.0D, 0.0D, 0.0D);
        }
        Vec3d retreat = horizontal.normalize();
        Vec3d lateral = new Vec3d(-retreat.z, 0.0D, retreat.x);
        Vec3d anchor = target.getPos().add(retreat.multiply(desiredDistance));
        Vec3d[] candidates = new Vec3d[] {
            anchor.add(lateral.multiply(1.5D)),
            anchor.subtract(lateral.multiply(1.5D)),
            anchor
        };
        Vec3d best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (Vec3d candidate : candidates) {
            if (!isWalkableCombatStandPoint(companion, BlockPos.ofFloored(candidate))) {
                continue;
            }
            double score = scoreThreatAwareSpacingCandidate(candidate, target.getPos(), owner.getPos(), desiredDistance);
            if (score > bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        return best;
    }

    private boolean isWalkableCombatStandPoint(CompanionEntity companion, BlockPos candidate) {
        var world = companion.getWorld();
        var feet = world.getBlockState(candidate);
        var head = world.getBlockState(candidate.up());
        var ground = world.getBlockState(candidate.down());
        return !feet.blocksMovement() && !head.blocksMovement() && ground.blocksMovement();
    }

    private static double scoreCloseRepositionCandidate(Vec3d candidate, Vec3d targetPos, Vec3d ownerPos) {
        double targetDistancePenalty = candidate.squaredDistanceTo(targetPos);
        double ownerDistancePenalty = candidate.squaredDistanceTo(ownerPos) * 0.08D;
        return -(targetDistancePenalty + ownerDistancePenalty);
    }

    private static double scoreVerticalRepositionCandidate(Vec3d candidate, Vec3d targetPos, Vec3d ownerPos, double verticalDelta) {
        double targetDistancePenalty = candidate.squaredDistanceTo(targetPos) * 0.9D;
        double ownerDistancePenalty = candidate.squaredDistanceTo(ownerPos) * 0.06D;
        double verticalBias = Math.abs(verticalDelta) * 0.35D;
        return -(targetDistancePenalty + ownerDistancePenalty) - verticalBias;
    }

    private static double scoreThreatAwareSpacingCandidate(Vec3d candidate, Vec3d targetPos, Vec3d ownerPos, double desiredDistance) {
        double targetDistance = Math.sqrt(candidate.squaredDistanceTo(targetPos));
        double desiredPenalty = Math.abs(targetDistance - desiredDistance) * 2.2D;
        double ownerDistancePenalty = candidate.squaredDistanceTo(ownerPos) * 0.04D;
        return -(desiredPenalty + ownerDistancePenalty);
    }

    private MobEntity selectTarget(CompanionEntity companion, ServerPlayerEntity owner) {
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.COMBAT_SUPPORT
            && companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.GUARD_AREA
            && companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.PATROL_AREA
            && !isOwnerUnderThreat(owner, companion)) {
            return null;
        }

        String requestedTarget = CombatTargeting.normalizeRequestedTarget(companion.getBehaviorSettings().getRequestedCombatTarget());
        List<MobEntity> hostiles = companion.getWorld()
            .getEntitiesByClass(
                MobEntity.class,
                companion.getBoundingBox().expand(SCAN_RANGE),
                hostile -> hostile.isAlive()
                    && isCombatThreat(hostile)
                    && isSafeToEngage(companion, hostile, owner)
                    && matchesGuardArea(hostile, companion)
                    && matchesRequestedTarget(hostile, requestedTarget)
            );

        if (hostiles.isEmpty() && !requestedTarget.isBlank()) {
            return null;
        }

        return hostiles.stream()
            .max(Comparator.comparingDouble(hostile -> scoreTarget(companion, owner, hostile)))
            .orElse(null);
    }

    private boolean isCombatThreat(MobEntity hostile) {
        return hostile instanceof HostileEntity || hostile instanceof SlimeEntity;
    }

    private boolean matchesGuardArea(MobEntity hostile, CompanionEntity companion) {
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.GUARD_AREA
            && companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.PATROL_AREA) {
            return true;
        }
        BlockPos anchor = companion.getBehaviorSettings().getRequestedGuardAnchor();
        if (anchor == null) {
            return true;
        }
        double radius = Math.max(4.0D, companion.getBehaviorSettings().getRequestedGuardRadius() + 2.0D);
        return hostile.getBlockPos().isWithinDistance(anchor, radius)
            || hostile.squaredDistanceTo(companion) <= SCAN_RANGE * SCAN_RANGE;
    }

    private boolean shouldRetreat(CompanionEntity companion, ServerPlayerEntity owner) {
        float healthRatio = companion.getHealth() / companion.getMaxHealth();
        int nearbyHostiles = companion.getPerceptionSnapshot().nearbyHostileCount();
        double crowdPressure = crowdPressure(companion);
        double typedConfidence = this.lastTargetTypeKey.isBlank()
            ? 0.5D
            : companion.getMemorySystem().getActionOutcome("combat_" + this.lastTargetTypeKey).successRate();
        return healthRatio <= 0.35F
            || (healthRatio <= 0.5F && nearbyHostiles >= 3)
            || owner.getHealth() <= 6.0F
            || crowdPressure >= 14.0D
            || (crowdPressure >= 9.0D && typedConfidence < 0.45D);
    }

    private void retreat(CompanionEntity companion, ServerPlayerEntity owner) {
        MobEntity currentTarget = companion.getTarget() instanceof MobEntity hostile && isCombatThreat(hostile) ? hostile : null;
        companion.setTarget(null);
        this.lastTargetUuid = null;
        this.disengageUntilTick = companion.getWorld().getTime() + 80L;
        Vec3d retreatVector = companion.getPos().subtract(owner.getPos());
        if (retreatVector.lengthSquared() < 0.001D) {
            retreatVector = new Vec3d(1.0D, 0.0D, 0.0D);
        }
        Vec3d retreatPos = owner.getPos().add(retreatVector.normalize().multiply(3.0D));
        companion.getNavigation().startMovingTo(retreatPos.x, retreatPos.y, retreatPos.z, 1.2D);
        if (companion.getWorld().getTime() - this.lastRetreatTick > 100) {
            this.lastRetreatTick = companion.getWorld().getTime();
            companion.getMemorySystem().record(
                MemoryEventType.HAZARD,
                "Retreated to safer positioning due to health or threat pressure",
                5,
                companion.getWorld().getTime(),
                companion.getBlockPos()
            );
            companion.getMemorySystem().recordActionOutcome(
                "combat_support",
                false,
                companion.getWorld().getTime(),
                companion.getBlockPos(),
                "Disengaged from combat due to low health or heavy pressure"
            );
            recordTypedCombatOutcome(
                companion,
                currentTarget != null ? hostileTypeKey(currentTarget) : this.lastTargetTypeKey,
                false,
                companion.getBlockPos()
            );
            String summary = "Disengaged from combat due to low health or heavy pressure";
            companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
                false,
                summary,
                combatOutcomeKind("retreat", summary),
                companion.getWorld().getTime()
            );
            companion.getBehaviorSettings().setLastWorkCycleSummary("combat:retreat");
            if (companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.COMBAT_SUPPORT) {
                finishExplicitCombat(companion);
            }
            AiCompanionMod.LOGGER.info("Combat result: retreating to safer position near owner={}", owner.getName().getString());
        }
        this.lastTargetTypeKey = "";
        this.lastObservedTargetHealth = Float.NaN;
        this.noTargetTicks = 0;
        this.unreachableTicks = 0;
        this.lastManualAttackTick = 0L;
        this.lastSwingFailureTick = 0L;
        this.lastNavigationPressureTick = 0L;
        this.lastVerifiedHitTick = 0L;
        this.lastCloseRepositionTick = 0L;
    }

    private boolean isOwnerUnderThreat(ServerPlayerEntity owner, CompanionEntity companion) {
        return !companion.getWorld()
            .getEntitiesByClass(MobEntity.class, owner.getBoundingBox().expand(8.0D), hostile -> hostile.isAlive() && isCombatThreat(hostile) && hostile.getTarget() == owner)
            .isEmpty();
    }

    private boolean isSafeToEngage(CompanionEntity companion, MobEntity hostile, ServerPlayerEntity owner) {
        if (hostile instanceof CreeperEntity && companion.getHealth() < 12.0F) {
            return false;
        }
        if (hostile.squaredDistanceTo(owner) > SCAN_RANGE * SCAN_RANGE && hostile.getTarget() != owner) {
            return false;
        }
        return !(hostile.isOnFire() && companion.getHealth() < 10.0F);
    }

    private double scoreTarget(CompanionEntity companion, ServerPlayerEntity owner, MobEntity hostile) {
        var habit = companion.getHabitAnalyzer().snapshot();
        boolean ownerFragile = owner.getHealth() <= 8.0F;
        boolean ownerNear = companion.squaredDistanceTo(owner) <= 64.0D;
        double score = 0.0D;
        if (hostile.getTarget() == owner) {
            score += 15.0D;
        }
        if (hostile.getTarget() == companion) {
            score += 10.0D;
        }
        score += dangerWeight(hostile);
        score += Math.max(0.0D, 16.0D - companion.distanceTo(hostile));
        score += Math.max(0.0D, 10.0D - Math.sqrt(hostile.squaredDistanceTo(owner)));
        score += habit.combatRatio() > 0.18F ? 1.5D : 0.0D;
        score += ownerFragile ? 3.0D : 0.0D;
        double typedSuccess = companion.getMemorySystem().getActionOutcome("combat_" + hostileTypeKey(hostile)).successRate();
        score += (typedSuccess - 0.5D) * 4.0D;
        score += typedSuccess >= 0.65D ? 1.5D : 0.0D;
        score -= !ownerNear && !ownerFragile ? 2.0D : 0.0D;
        score -= hostile instanceof CreeperEntity && companion.distanceTo(hostile) < 4.0D ? 6.0D : 0.0D;
        score -= hostile instanceof SkeletonEntity && companion.getPerceptionSnapshot().nearbyHazardBlocks() > 0 ? 2.0D : 0.0D;
        score -= companion.getHealth() < 10.0F ? dangerWeight(hostile) * 0.5D : 0.0D;
        score -= hostile instanceof CreeperEntity && !ownerFragile && companion.getHealth() < 14.0F ? 4.0D : 0.0D;
        return score;
    }

    private double dangerWeight(MobEntity hostile) {
        if (hostile instanceof CreeperEntity) {
            return 12.0D;
        }
        if (hostile instanceof WitchEntity) {
            return 10.0D;
        }
        if (hostile instanceof SkeletonEntity) {
            return 8.0D;
        }
        if (hostile instanceof SpiderEntity) {
            return 6.0D;
        }
        return 5.0D;
    }

    private double attackSpeed(CompanionEntity companion) {
        AggressionLevel aggression = companion.getBehaviorSettings().getAggression();
        var habit = companion.getHabitAnalyzer().snapshot();
        double typedSuccess = this.lastTargetTypeKey.isBlank()
            ? 0.5D
            : companion.getMemorySystem().getActionOutcome("combat_" + this.lastTargetTypeKey).successRate();
        double typedBias = (typedSuccess - 0.5D) * 0.16D;
        double equipmentBias = preferredEquipmentBias(companion, typedSuccess);
        double habitBias = switch (habit.combatConfidence()) {
            case "battle-tested" -> 0.08D;
            case "cautious" -> -0.05D;
            default -> 0.0D;
        };
        return switch (aggression) {
            case DEFENSIVE -> 1.0D + habitBias + typedBias + equipmentBias;
            case BALANCED -> 1.15D + habitBias + typedBias + equipmentBias;
            case AGGRESSIVE -> 1.3D + habitBias + typedBias + equipmentBias;
        };
    }

    private double crowdPressure(CompanionEntity companion) {
        return companion.getWorld()
            .getEntitiesByClass(MobEntity.class, companion.getBoundingBox().expand(SCAN_RANGE), hostile -> hostile.isAlive() && isCombatThreat(hostile))
            .stream()
            .mapToDouble(this::dangerWeight)
            .sum();
    }

    private double preferredEquipmentBias(CompanionEntity companion, double typedSuccess) {
        boolean holdingShield = companion.getOffHandStack().isOf(net.minecraft.item.Items.SHIELD);
        boolean holdingWeapon = companion.getMainHandStack().getName().getString().toLowerCase(Locale.ROOT).contains("sword")
            || companion.getMainHandStack().getName().getString().toLowerCase(Locale.ROOT).contains("axe");
        if (!this.lastTargetTypeKey.isBlank() && (this.lastTargetTypeKey.contains("skeleton") || this.lastTargetTypeKey.contains("creeper"))) {
            return holdingShield ? 0.06D : -0.04D;
        }
        if (typedSuccess >= 0.6D) {
            return holdingWeapon ? 0.05D : -0.03D;
        }
        return 0.0D;
    }

    private void recordTypedCombatOutcome(CompanionEntity companion, String hostileTypeKey, boolean success, BlockPos pos) {
        if (hostileTypeKey == null || hostileTypeKey.isBlank()) {
            return;
        }
        companion.getMemorySystem().recordActionOutcome(
            "combat_" + hostileTypeKey,
            success,
            companion.getWorld().getTime(),
            pos,
            (success ? "Won against " : "Retreated from ") + hostileTypeKey
        );
    }

    private void abortExplicitCombat(CompanionEntity companion, BlockPos pos, String summary) {
        companion.getMemorySystem().recordActionOutcome(
            "combat_support",
            false,
            companion.getWorld().getTime(),
            pos,
            summary
        );
        recordTypedCombatOutcome(companion, this.lastTargetTypeKey, false, pos);
        companion.getBehaviorSettings().recordRuntimeActionResultForActiveTask(
            false,
            summary,
            combatOutcomeKind("abort", summary),
            companion.getWorld().getTime()
        );
        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:abort");
        finishExplicitCombat(companion);
        AiCompanionMod.LOGGER.info("Combat result: aborted reason={}", summary);
    }

    static String combatOutcomeKind(String phase, String summary) {
        String normalizedPhase = phase == null ? "" : phase.toLowerCase(Locale.ROOT);
        String normalizedSummary = summary == null ? "" : summary.toLowerCase(Locale.ROOT);
        return switch (normalizedPhase) {
            case "kill" -> "target_eliminated";
            case "retreat" -> "retreated_pressure";
            case "abort" -> {
                if (normalizedSummary.contains("could not reach")) {
                    yield "target_unreachable";
                }
                if (normalizedSummary.contains("no nearby hostile remained")) {
                    yield "no_target_remaining";
                }
                if (normalizedSummary.contains("no reachable hostile matched")) {
                    yield "target_not_found";
                }
                yield "combat_aborted";
            }
            default -> normalizedSummary.isBlank() ? "combat_result" : "combat_result_recorded";
        };
    }

    private void finishExplicitCombat(CompanionEntity companion) {
        if (companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.COMBAT_SUPPORT) {
            return;
        }
        companion.getBehaviorSettings().setRequestedCombatTarget("");
        companion.getBehaviorSettings().setCurrentDirective(
            companion.getBehaviorSettings().resolvePostTaskDirective(companion.getPerceptionSnapshot().isOwnerFarAway())
        );
        companion.setTarget(null);
        clearTracking(companion);
    }

    private void clearTracking(CompanionEntity companion) {
        companion.setTarget(null);
        this.lastTargetUuid = null;
        this.lastTargetTypeKey = "";
        this.lastObservedTargetHealth = Float.NaN;
        this.noTargetTicks = 0;
        this.unreachableTicks = 0;
        this.lastManualAttackTick = 0L;
        this.lastSwingFailureTick = 0L;
        this.lastNavigationPressureTick = 0L;
        this.lastVerifiedHitTick = 0L;
        this.lastCloseRepositionTick = 0L;
    }

    private String hostileTypeKey(MobEntity hostile) {
        String id = Registries.ENTITY_TYPE.getId(hostile.getType()).getPath().toLowerCase(Locale.ROOT);
        return normalizeHostileTypeKey(id);
    }

    static boolean requestedTargetMatchesHostileTypeForTest(String hostileType, String requestedTarget) {
        return matchesRequestedTarget(hostileType, requestedTarget);
    }

    static boolean isCombatThreatClassForTest(Class<? extends MobEntity> entityClass) {
        return HostileEntity.class.isAssignableFrom(entityClass) || SlimeEntity.class.isAssignableFrom(entityClass);
    }

    static boolean shouldAbortForMissingTarget(int noTargetTicks) {
        return noTargetTicks >= NO_TARGET_ABORT_TICKS;
    }

    static boolean shouldAbortForLostPursuit(int noTargetTicks) {
        return noTargetTicks >= LOST_TARGET_PURSUIT_ABORT_TICKS;
    }

    static boolean shouldAttemptCloseRangeReengageForTest(double distance, boolean canSee, long ticksSinceLastAttack) {
        return shouldAttemptCloseRangeReengage(distance, canSee, ticksSinceLastAttack);
    }

    static boolean shouldAttemptCloseRangeRepositionForTest(double distance, boolean canSee, int unreachableTicks, long ticksSinceLastReposition) {
        return shouldAttemptCloseRangeReposition(distance, canSee, unreachableTicks, ticksSinceLastReposition);
    }

    static boolean shouldAttemptVerticalRepositionForTest(double distance, boolean canSee, double verticalDelta, int unreachableTicks, long ticksSinceLastReposition) {
        return shouldAttemptVerticalReposition(distance, canSee, verticalDelta, unreachableTicks, ticksSinceLastReposition);
    }

    static boolean shouldAttemptThreatAwareSpacingForTest(String hostileType, double distance, boolean canSee) {
        return shouldAttemptThreatAwareSpacing(distance, desiredEngagementDistanceForType(normalizeHostileTypeKey(hostileType)), canSee);
    }

    static double desiredEngagementDistanceForTest(String hostileType) {
        return desiredEngagementDistanceForType(normalizeHostileTypeKey(hostileType));
    }

    static double desiredEngagementDistanceForContextTest(String hostileType, boolean holdingShield, boolean ownerFragile) {
        return desiredEngagementDistanceForContextTest(hostileType, holdingShield, ownerFragile, false);
    }

    static double desiredEngagementDistanceForContextTest(String hostileType, boolean holdingShield, boolean ownerFragile, boolean recentFailedCloseReengage) {
        return desiredEngagementDistanceForContextTest(hostileType, holdingShield, ownerFragile, recentFailedCloseReengage, false);
    }

    static double desiredEngagementDistanceForContextTest(
        String hostileType,
        boolean holdingShield,
        boolean ownerFragile,
        boolean recentSwingFailure,
        boolean recentNavigationPressure
    ) {
        return desiredEngagementDistanceForContextTest(
            hostileType,
            holdingShield,
            ownerFragile,
            recentSwingFailure,
            recentNavigationPressure,
            false
        );
    }

    static double desiredEngagementDistanceForContextTest(
        String hostileType,
        boolean holdingShield,
        boolean ownerFragile,
        boolean recentSwingFailure,
        boolean recentNavigationPressure,
        boolean recentVerifiedHit
    ) {
        return desiredEngagementDistanceForType(
            normalizeHostileTypeKey(hostileType),
            holdingShield,
            ownerFragile,
            recentSwingFailure && !recentVerifiedHit,
            recentNavigationPressure && !recentVerifiedHit
        );
    }

    static double desiredEngagementDistanceForRecoveryAgeTest(
        String hostileType,
        boolean holdingShield,
        boolean ownerFragile,
        boolean recentSwingFailure,
        boolean recentNavigationPressure,
        int verifiedHitAgeTicks
    ) {
        String normalizedHostileType = normalizeHostileTypeKey(hostileType);
        boolean recentVerifiedHit = verifiedHitAgeTicks >= 0
            && verifiedHitAgeTicks <= verifiedHitSuppressionWindowForType(normalizedHostileType);
        return desiredEngagementDistanceForType(
            normalizedHostileType,
            holdingShield,
            ownerFragile,
            recentSwingFailure && !recentVerifiedHit,
            recentNavigationPressure && !recentVerifiedHit
        );
    }

    static boolean shouldAbortForUnreachableTarget(int unreachableTicks) {
        return unreachableTicks >= UNREACHABLE_ABORT_TICKS;
    }

    static boolean shouldContinueExplicitPursuitForTest(String hostileType, String requestedTarget, double companionDistance, double ownerDistance) {
        return shouldContinueExplicitPursuit(
            normalizeHostileTypeKey(hostileType),
            CombatTargeting.normalizeRequestedTarget(requestedTarget),
            false,
            companionDistance,
            ownerDistance
        );
    }

    static boolean shouldContinueExplicitPursuitForTest(
        String hostileType,
        String requestedTarget,
        boolean nearbyOnly,
        double companionDistance,
        double ownerDistance
    ) {
        return shouldContinueExplicitPursuit(
            normalizeHostileTypeKey(hostileType),
            CombatTargeting.normalizeRequestedTarget(requestedTarget),
            nearbyOnly,
            companionDistance,
            ownerDistance
        );
    }

    private boolean matchesRequestedTarget(MobEntity hostile, String requestedTarget) {
        return matchesRequestedTarget(hostileTypeKey(hostile), requestedTarget);
    }

    private static boolean matchesRequestedTarget(String hostileType, String requestedTarget) {
        String normalizedRequestedTarget = CombatTargeting.normalizeRequestedTarget(requestedTarget);
        if (normalizedRequestedTarget.isBlank() || normalizedRequestedTarget.equals("hostile")) {
            return true;
        }
        String normalizedHostileType = normalizeHostileTypeKey(hostileType);
        return normalizedHostileType.equals(normalizedRequestedTarget) || normalizedHostileType.contains(normalizedRequestedTarget);
    }

    private boolean canContinueExplicitPursuit(CompanionEntity companion, ServerPlayerEntity owner, MobEntity target) {
        if (target == null || !target.isAlive() || !isCombatThreat(target) || !isSafeToEngage(companion, target, owner)) {
            return false;
        }
        return shouldContinueExplicitPursuit(
            hostileTypeKey(target),
            CombatTargeting.normalizeRequestedTarget(companion.getBehaviorSettings().getRequestedCombatTarget()),
            companion.getBehaviorSettings().isRequestedCombatNearbyOnly(),
            companion.distanceTo(target),
            owner.distanceTo(target)
        );
    }

    private static boolean shouldContinueExplicitPursuit(
        String normalizedHostileType,
        String normalizedRequestedTarget,
        boolean nearbyOnly,
        double companionDistance,
        double ownerDistance
    ) {
        if (normalizedHostileType == null || normalizedHostileType.isBlank()) {
            return false;
        }
        if (!matchesRequestedTarget(normalizedHostileType, normalizedRequestedTarget)) {
            return false;
        }
        double pursuitRange = CombatTargeting.pursuitRange(nearbyOnly);
        return companionDistance <= pursuitRange || ownerDistance <= pursuitRange;
    }

    private static boolean shouldAttemptCloseRangeReengage(double distance, boolean canSee, long ticksSinceLastAttack) {
        return canSee && distance <= CLOSE_REENGAGE_RANGE && ticksSinceLastAttack >= MANUAL_ATTACK_COOLDOWN_TICKS;
    }

    private static boolean shouldAttemptCloseRangeReposition(
        double distance,
        boolean canSee,
        int unreachableTicks,
        long ticksSinceLastReposition
    ) {
        return !canSee
            && distance <= CLOSE_REPOSITION_RANGE
            && unreachableTicks >= CLOSE_OBSTRUCTION_REPOSITION_TICKS
            && ticksSinceLastReposition >= CLOSE_REPOSITION_COOLDOWN_TICKS;
    }

    private static boolean shouldAttemptVerticalReposition(
        double distance,
        boolean canSee,
        double verticalDelta,
        int unreachableTicks,
        long ticksSinceLastReposition
    ) {
        double absoluteVerticalDelta = Math.abs(verticalDelta);
        return !canSee
            && distance <= CLOSE_VERTICAL_REPOSITION_RANGE
            && absoluteVerticalDelta >= 0.8D
            && absoluteVerticalDelta <= MAX_VERTICAL_REPOSITION_DELTA
            && unreachableTicks >= CLOSE_OBSTRUCTION_REPOSITION_TICKS
            && ticksSinceLastReposition >= CLOSE_REPOSITION_COOLDOWN_TICKS;
    }

    private static boolean shouldAttemptThreatAwareSpacing(double distance, double desiredDistance, boolean canSee) {
        return canSee && desiredDistance > ATTACK_REACH && distance < desiredDistance - THREAT_SPACING_BUFFER;
    }

    private static double desiredEngagementDistanceForType(String hostileTypeKey) {
        return desiredEngagementDistanceForType(hostileTypeKey, false, false, false, false);
    }

    private static double desiredEngagementDistanceForType(String hostileTypeKey, boolean holdingShield, boolean ownerFragile) {
        return desiredEngagementDistanceForType(hostileTypeKey, holdingShield, ownerFragile, false, false);
    }

    private static double desiredEngagementDistanceForType(
        String hostileTypeKey,
        boolean holdingShield,
        boolean ownerFragile,
        boolean recentSwingFailure,
        boolean recentNavigationPressure
    ) {
        double base = ATTACK_REACH;
        if (hostileTypeKey == null || hostileTypeKey.isBlank()) {
            return base;
        }
        if (hostileTypeKey.contains("creeper")) {
            base = 5.25D;
        } else if (hostileTypeKey.contains("skeleton") || hostileTypeKey.contains("witch")) {
            base = 4.5D;
        }
        if (holdingShield && (hostileTypeKey.contains("creeper") || hostileTypeKey.contains("skeleton") || hostileTypeKey.contains("witch"))) {
            base -= 0.45D;
        }
        if (ownerFragile && (hostileTypeKey.contains("creeper") || hostileTypeKey.contains("skeleton") || hostileTypeKey.contains("witch"))) {
            base += 0.65D;
        }
        if (recentSwingFailure && (hostileTypeKey.contains("creeper") || hostileTypeKey.contains("skeleton") || hostileTypeKey.contains("witch"))) {
            base += 0.45D;
        }
        if (recentNavigationPressure && (hostileTypeKey.contains("creeper") || hostileTypeKey.contains("skeleton") || hostileTypeKey.contains("witch"))) {
            base += 0.2D;
        }
        return Math.max(ATTACK_REACH, base);
    }

    private double desiredEngagementDistance(CompanionEntity companion, ServerPlayerEntity owner, MobEntity hostile) {
        String hostileTypeKey = hostileTypeKey(hostile);
        long gameTime = gameTime(companion);
        return desiredEngagementDistanceForType(
            hostileTypeKey,
            companion.getOffHandStack().isOf(net.minecraft.item.Items.SHIELD),
            owner.getHealth() <= 8.0F,
            hasRecentSwingFailure(gameTime, hostileTypeKey),
            hasRecentNavigationPressure(gameTime, hostileTypeKey)
        );
    }

    private long gameTime(CompanionEntity companion) {
        return companion.getWorld().getTime();
    }

    private boolean hasRecentSwingFailure(long gameTime, String hostileTypeKey) {
        return this.lastSwingFailureTick > 0L
            && gameTime - this.lastSwingFailureTick <= RECENT_SWING_FAILURE_TICKS
            && !isPressureSuppressedByVerifiedHit(gameTime, this.lastSwingFailureTick, hostileTypeKey);
    }

    private boolean hasRecentNavigationPressure(long gameTime, String hostileTypeKey) {
        return this.lastNavigationPressureTick > 0L
            && gameTime - this.lastNavigationPressureTick <= RECENT_NAVIGATION_PRESSURE_TICKS
            && !isPressureSuppressedByVerifiedHit(gameTime, this.lastNavigationPressureTick, hostileTypeKey);
    }

    private boolean isPressureSuppressedByVerifiedHit(long gameTime, long pressureTick, String hostileTypeKey) {
        return this.lastVerifiedHitTick > pressureTick
            && this.lastVerifiedHitTick > 0L
            && gameTime - this.lastVerifiedHitTick <= verifiedHitSuppressionWindowForType(hostileTypeKey);
    }

    private static int verifiedHitSuppressionWindowForType(String hostileTypeKey) {
        if (hostileTypeKey == null || hostileTypeKey.isBlank()) {
            return RECENT_VERIFIED_HIT_RESET_TICKS;
        }
        if (hostileTypeKey.contains("creeper")) {
            return CREEPER_VERIFIED_HIT_RESET_TICKS;
        }
        if (hostileTypeKey.contains("skeleton") || hostileTypeKey.contains("witch")) {
            return RANGED_VERIFIED_HIT_RESET_TICKS;
        }
        return RECENT_VERIFIED_HIT_RESET_TICKS;
    }

    private static String normalizeHostileTypeKey(String hostileType) {
        if (hostileType == null) {
            return "";
        }
        return hostileType.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("_+", "_").replaceAll("^_|_$", "");
    }
}

