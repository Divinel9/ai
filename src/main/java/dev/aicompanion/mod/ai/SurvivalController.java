package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionFollowOwnerGoal;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.AutoEvacuation;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import dev.aicompanion.mod.AiCompanionMod;

public final class SurvivalController {
    private static final long NIGHT_SHELTER_INTERVAL = 80L;
    private static final double RECOVERY_ARRIVAL_RANGE = 2.5D;
    private static final double FORMATION_ARRIVAL_DISTANCE_SQ = 2.25D;
    private static final double RECOVERY_MOVE_SPEED = 1.1D;
    private static final double FALLBACK_FOLLOW_SPEED = 1.15D;
    private static final String RECOVERY_MODE_REGROUP = "regroup";
    private long lastRecoveryTick;
    private final DangerAnalyzer dangerAnalyzer = new DangerAnalyzer();
    private final AutoEvacuation autoEvacuation = new AutoEvacuation();

    public void tick(CompanionEntity companion) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        boolean explicitRecovery = companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.SURVIVAL_RECOVER;
        if (owner == null || companion.isInFirstContactSequence()) {
            return;
        }
        if (!explicitRecovery && companion.getTarget() != null) {
            return;
        }

        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        DangerAssessment assessment = this.dangerAnalyzer.assess(snapshot);
        boolean nightShelterBias = snapshot.isNight() && !assessment.immediateThreat();
        if (!explicitRecovery && !assessment.shouldRecover() && !nightShelterBias) {
            return;
        }

        long gameTime = companion.getWorld().getTime();
        long interval = explicitRecovery ? 10L : nightShelterBias ? NIGHT_SHELTER_INTERVAL : 40L;
        if (gameTime - this.lastRecoveryTick < interval) {
            return;
        }
        this.lastRecoveryTick = gameTime;

        try {
            double hpRatio = companion.getMaxHealth() > 0.0F
                ? (double) companion.getHealth() / (double) companion.getMaxHealth()
                : 1.0D;
            if (this.autoEvacuation.shouldEvacuate(hpRatio, snapshot.nearbyHostileCount(), snapshot.isNight())) {
                this.autoEvacuation.setHomeBase(owner.getBlockPos());
                Optional<BlockPos> evacTarget = this.autoEvacuation.getEvacuationTarget();
                if (evacTarget.isPresent()) {
                    companion.setTarget(null);
                    moveToRecoveryTarget(companion, owner, evacTarget.get(), RECOVERY_MOVE_SPEED * 1.15D);
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        this.autoEvacuation.emitEvacuationCode(evacTarget));
                    companion.getBehaviorSettings().setLastAutonomousDecision("emergency-evacuation");
                    return;
                }
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[SurvivalController] Swallowed exception", ignored); // evacuation check is non-critical
        }

        Optional<BlockPos> shelterPos = findNearbyShelter(companion, explicitRecovery ? companion.getBlockPos() : owner.getBlockPos());
        Optional<BlockPos> recoveryTarget = explicitRecovery
            ? chooseRequestedRecoveryTarget(companion, owner, shelterPos, assessment)
            : chooseRecoveryTarget(companion, owner, shelterPos);
        if (recoveryTarget.isPresent()) {
            BlockPos pos = recoveryTarget.get();
            String recoveryMode = requestedRecoveryMode(companion);
            if (explicitRecovery && hasReachedRecoveryTarget(companion, owner, pos, assessment)) {
                finishRequestedRecovery(companion, snapshot.isOwnerFarAway());
                companion.getBehaviorSettings().setLastWorkCycleSummary("survival_recover:arrived:" + recoveryMode);
                return;
            }
            companion.setTarget(null);
            moveToRecoveryTarget(companion, owner, pos, RECOVERY_MOVE_SPEED);
            companion.getMemorySystem().recordActionOutcome(
                "survival_recover",
                true,
                gameTime,
                pos,
                "Moving to a safer recovery position"
            );
            companion.getBehaviorSettings().setLastAutonomousDecision(explicitRecovery
                ? "player-recover-" + recoveryMode
                : nightShelterBias ? "night-return-shelter" : "recover-to-shelter");
            companion.getBehaviorSettings().setLastWorkCycleSummary("survival_recover:moving:" + recoveryMode);
            return;
        }

        if (explicitRecovery) {
            finishRequestedRecovery(companion, snapshot.isOwnerFarAway());
            companion.getBehaviorSettings().setLastWorkCycleSummary("survival_recover:fallback-owner");
        } else {
            companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.FOLLOW_PLAYER);
        }
        moveTowardOwnerFormation(companion, owner, FALLBACK_FOLLOW_SPEED);
    }

    private Optional<BlockPos> findNearbyShelter(CompanionEntity companion, BlockPos ownerPos) {
        return companion.getMemorySystem().findNearestPointOfInterest("shelter", ownerPos, 40.0D)
            .map(PointOfInterestMemory::position)
            .map(BlockPos::toImmutable);
    }

    private Optional<BlockPos> chooseRecoveryTarget(CompanionEntity companion, ServerPlayerEntity owner, Optional<BlockPos> shelterPos) {
        boolean ownerUnderPressure = owner.hurtTime > 0 || companion.getPerceptionSnapshot().nearbyHostileCount() >= 2;
        boolean hungry = companion.getPerceptionSnapshot().isCompanionHungry();
        Optional<BlockPos> farmPos = hungry
            ? companion.getMemorySystem().findNearestPointOfInterest("farm", companion.getBlockPos(), 20.0D).map(PointOfInterestMemory::position)
            : Optional.empty();
        Optional<BlockPos> safeArea = findSafeAreaNearHazardEdge(companion);
        double bestScore = Double.NEGATIVE_INFINITY;
        BlockPos best = null;
        if (shelterPos.isPresent()) {
            double score = 8.0D;
            score += ownerUnderPressure ? 4.0D : 0.0D;
            score += hungry ? 2.0D : 0.0D;
            score += shelterPos.get().isWithinDistance(companion.getBlockPos(), 12.0D) ? 1.5D : 0.0D;
            if (score > bestScore) {
                bestScore = score;
                best = shelterPos.get();
            }
        }
        if (farmPos.isPresent() && hungry && companion.getMemorySystem().getAverageSuccessRate("farm_") >= 0.45D) {
            double score = 6.0D + companion.getMemorySystem().getAverageSuccessRate("farm_") * 3.0D;
            if (score > bestScore) {
                bestScore = score;
                best = farmPos.get();
            }
        }
        if (safeArea.isPresent()) {
            double score = 5.5D + (ownerUnderPressure ? -1.5D : 0.5D);
            if (score > bestScore) {
                bestScore = score;
                best = safeArea.get();
            }
        }
        if (best != null) {
            return Optional.of(best.toImmutable());
        }
        return Optional.of(owner.getBlockPos().toImmutable());
    }

    private Optional<BlockPos> chooseRequestedRecoveryTarget(
        CompanionEntity companion,
        ServerPlayerEntity owner,
        Optional<BlockPos> shelterPos,
        DangerAssessment assessment
    ) {
        Optional<BlockPos> safeArea = findSafeAreaNearHazardEdge(companion);
        return switch (requestedRecoveryMode(companion)) {
            case "hide" -> shelterPos
                .or(() -> safeArea)
                .or(() -> Optional.of(owner.getBlockPos().toImmutable()));
            case RECOVERY_MODE_REGROUP -> desiredFollowTarget(companion, owner)
                .or(() -> Optional.of(owner.getBlockPos().toImmutable()))
                .or(() -> shelterPos);
            case "retreat" -> safeArea
                .or(() -> shelterPos)
                .or(() -> assessment.immediateThreat() ? Optional.of(owner.getBlockPos().toImmutable()) : Optional.empty());
            default -> chooseRecoveryTarget(companion, owner, shelterPos);
        };
    }

    private Optional<BlockPos> findSafeAreaNearHazardEdge(CompanionEntity companion) {
        return companion.getMemorySystem().findNearestPointOfInterest("hazard_edge", companion.getBlockPos(), 18.0D)
            .map(PointOfInterestMemory::position)
            .map(hazard -> {
                BlockPos origin = companion.getBlockPos();
                int dx = Integer.compare(origin.getX(), hazard.getX());
                int dz = Integer.compare(origin.getZ(), hazard.getZ());
                if (dx == 0 && dz == 0) {
                    dx = 1;
                }
                return origin.add(dx * 6, 0, dz * 6).toImmutable();
            });
    }

    private boolean hasReachedRecoveryTarget(CompanionEntity companion, ServerPlayerEntity owner, BlockPos target, DangerAssessment assessment) {
        if (requestedRecoveryMode(companion).equals(RECOVERY_MODE_REGROUP)) {
            Optional<BlockPos> followTarget = desiredFollowTarget(companion, owner);
            if (followTarget.isPresent()) {
                return squaredDistanceTo(companion, followTarget.get()) <= FORMATION_ARRIVAL_DISTANCE_SQ;
            }
            return owner.getBlockPos().isWithinDistance(
                companion.getBlockPos(),
                CompanionFollowOwnerGoal.effectiveFollowDistance(companion, true)
            );
        }
        return target.isWithinDistance(companion.getBlockPos(), RECOVERY_ARRIVAL_RANGE) && !assessment.immediateThreat();
    }

    private void finishRequestedRecovery(CompanionEntity companion, boolean ownerFarAway) {
        companion.getBehaviorSettings().setRequestedRecoveryMode("");
        companion.getBehaviorSettings().setCurrentDirective(companion.getBehaviorSettings().resolvePostTaskDirective(ownerFarAway));
    }

    private String requestedRecoveryMode(CompanionEntity companion) {
        return RecoveryTargeting.normalizeRequestedMode(companion.getBehaviorSettings().getRequestedRecoveryMode());
    }

    private void moveToRecoveryTarget(CompanionEntity companion, ServerPlayerEntity owner, BlockPos target, double baseSpeed) {
        double speed = baseSpeed * CompanionFollowOwnerGoal.runtimeMovementSpeedMultiplier(companion);
        companion.getNavigation().startMovingTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D, speed);
    }

    private void moveTowardOwnerFormation(CompanionEntity companion, ServerPlayerEntity owner, double baseSpeed) {
        Optional<BlockPos> followTarget = desiredFollowTarget(companion, owner);
        if (followTarget.isPresent()) {
            moveToRecoveryTarget(companion, owner, followTarget.get(), baseSpeed);
            return;
        }
        companion.getNavigation().startMovingTo(
            owner,
            baseSpeed * CompanionFollowOwnerGoal.runtimeMovementSpeedMultiplier(companion)
        );
    }

    private Optional<BlockPos> desiredFollowTarget(CompanionEntity companion, ServerPlayerEntity owner) {
        return CompanionFollowOwnerGoal.resolveFollowTarget(companion, owner.getBlockPos(), owner.getHorizontalFacing(), true);
    }

    private static double squaredDistanceTo(CompanionEntity companion, BlockPos target) {
        return companion.squaredDistanceTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D);
    }
}
