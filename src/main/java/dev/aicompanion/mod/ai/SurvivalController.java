package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

public final class SurvivalController {
    private static final long NIGHT_SHELTER_INTERVAL = 80L;
    private static final double RECOVERY_ARRIVAL_RANGE = 2.5D;
    private long lastRecoveryTick;
    private final DangerAnalyzer dangerAnalyzer = new DangerAnalyzer();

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
            companion.getNavigation().startMovingTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 1.1D);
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
        companion.getNavigation().startMovingTo(owner, 1.15D);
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
            case "regroup" -> Optional.of(owner.getBlockPos().toImmutable())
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
        if (requestedRecoveryMode(companion).equals("regroup")) {
            return owner.getBlockPos().isWithinDistance(companion.getBlockPos(), companion.getDesiredFollowDistance());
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
}
