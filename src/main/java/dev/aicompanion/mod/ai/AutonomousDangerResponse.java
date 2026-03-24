package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.PersonalityRiskThreshold;
import dev.aicompanion.mod.entity.CompanionFollowOwnerGoal;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Optional;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

/**
 * 자율 행동 Level 2: 위험 자동 회피.
 * CompanionBrain에서 매 틱 호출. idle이 아니어도 동작.
 */
public final class AutonomousDangerResponse {
    private static final int FLEE_COOLDOWN_TICKS = 60;
    private static final int CRITICAL_DANGER_THRESHOLD = 5;
    private static final int FEAR_FLEE_THRESHOLD = 3;
    private static final int CAUTIOUS_FLEE_THRESHOLD = 2;
    private static final double LOW_CONFIDENCE_THRESHOLD = 0.3D;
    private static final double FLEE_SPEED = 1.2D;
    private static final String CREEPER_ALERT_PREFIX = "alert:creeper:";
    private static final String RECOVERY_MODE_REGROUP = "regroup";
    private final PersonalityRiskThreshold personalityRiskThreshold = new PersonalityRiskThreshold();

    private int fleeCooldown;

    public void tick(CompanionEntity companion) {
        if (this.fleeCooldown > 0) {
            this.fleeCooldown--;
            return;
        }

        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        if (snapshot == null) {
            return;
        }

        int dangerLevel = snapshot.dangerLevel();

        if (shouldFleeToPlayer(companion, snapshot, dangerLevel)) {
            fleeToPlayer(companion);
            this.fleeCooldown = FLEE_COOLDOWN_TICKS;
            companion.getBehaviorSettings().setRequestedRecoveryMode(RECOVERY_MODE_REGROUP);
            companion.getBehaviorSettings().setLastAutonomousDecision("danger:flee:regroup");
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "autonomy:flee:danger=" + dangerLevel + ":health=" + (int) snapshot.companionHealth()
            );
        }
    }

    static boolean shouldFleeToPlayer(CompanionPerceptionSnapshot snapshot, int dangerLevel) {
        if (dangerLevel >= CRITICAL_DANGER_THRESHOLD) {
            return true;
        }
        if (snapshot.isCompanionLowHealth() && snapshot.nearbyHostileCount() > 0) {
            return true;
        }
        return false;
    }

    private boolean shouldFleeToPlayer(CompanionEntity companion, CompanionPerceptionSnapshot snapshot, int dangerLevel) {
        if (shouldFleeToPlayer(snapshot, dangerLevel)) {
            return true;
        }
        String summary = companion.getBehaviorSettings().getLastWorkCycleSummary();
        EmotionState emotion = companion.getEmotionController().getCurrent();
        if (summary.startsWith(CREEPER_ALERT_PREFIX) && emotion == EmotionState.AFRAID) {
            return true;
        }
        if (emotion == EmotionState.AFRAID && dangerLevel >= CAUTIOUS_FLEE_THRESHOLD) {
            return true;
        }
        if (summary.startsWith(CREEPER_ALERT_PREFIX) && dangerLevel >= FEAR_FLEE_THRESHOLD) {
            return true;
        }
        int riskDistance = this.personalityRiskThreshold.getDangerBlockDistance(companion.getOperationalPersonalityType());
        double confidence = companion.getConfidenceTracker().getConfidence();
        if (riskDistance >= 6 && dangerLevel >= CAUTIOUS_FLEE_THRESHOLD) {
            return true;
        }
        return confidence <= LOW_CONFIDENCE_THRESHOLD
            && emotion.getPriority() >= EmotionState.ALERT.getPriority()
            && (dangerLevel >= CAUTIOUS_FLEE_THRESHOLD || snapshot.nearbyHostileCount() > 0);
    }

    private void fleeToPlayer(CompanionEntity companion) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) {
            return;
        }
        double speed = FLEE_SPEED * CompanionFollowOwnerGoal.runtimeMovementSpeedMultiplier(companion);
        Optional<BlockPos> followTarget = CompanionFollowOwnerGoal.resolveFollowTarget(
            companion,
            owner.getBlockPos(),
            owner.getHorizontalFacing(),
            true
        );
        if (followTarget.isPresent()) {
            BlockPos target = followTarget.get();
            companion.getNavigation().startMovingTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D, speed);
            return;
        }
        BlockPos playerPos = owner.getBlockPos();
        companion.getNavigation().startMovingTo(
            playerPos.getX() + 0.5D, playerPos.getY(), playerPos.getZ() + 0.5D, speed
        );
    }

    public void reset() {
        this.fleeCooldown = 0;
    }

    int getFleeCooldown() {
        return this.fleeCooldown;
    }
}
