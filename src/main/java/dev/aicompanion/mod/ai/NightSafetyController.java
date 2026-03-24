package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionFollowOwnerGoal;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Optional;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

/**
 * 야간 자동 안전 행동.
 * 밤이고 idle이면 플레이어 가까이 따라가고, 적 있으면 경계.
 */
public final class NightSafetyController {
    private static final double NIGHT_FOLLOW_DISTANCE = 4.0;
    private static final double NIGHT_FOLLOW_SPEED = 0.8D;
    private static final int CHECK_INTERVAL = 40;
    private static final int ALERT_CHECK_INTERVAL = 20;
    private static final String CREEPER_ALERT_PREFIX = "alert:creeper:";

    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) {
            this.cooldown--;
            return;
        }

        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        if (snapshot == null || !snapshot.isNight()) {
            return;
        }

        CompanionDirective directive = companion.getBehaviorSettings().getCurrentDirective();
        if (directive != CompanionDirective.FOLLOW_PLAYER && directive != CompanionDirective.OBSERVE_WORLD) {
            return;
        }

        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) {
            return;
        }

        Optional<BlockPos> followTarget = CompanionFollowOwnerGoal.resolveFollowTarget(
            companion,
            owner.getBlockPos(),
            owner.getHorizontalFacing(),
            true
        );
        double dist = followTarget.isPresent()
            ? squaredDistanceTo(companion, followTarget.get())
            : companion.squaredDistanceTo(owner);
        boolean urgentRegroup = shouldForceRegroup(companion);
        if (urgentRegroup || shouldFollowOwner(companion, dist)) {
            double speed = NIGHT_FOLLOW_SPEED * CompanionFollowOwnerGoal.runtimeMovementSpeedMultiplier(companion);
            if (followTarget.isPresent()) {
                BlockPos target = followTarget.get();
                companion.getNavigation().startMovingTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D, speed);
            } else {
                companion.getNavigation().startMovingTo(
                    owner.getX(), owner.getY(), owner.getZ(), speed
                );
            }
            companion.getBehaviorSettings().setLastWorkCycleSummary(summaryCodeForTest(true));
        } else {
            companion.getBehaviorSettings().setLastWorkCycleSummary(summaryCodeForTest(false));
        }

        this.cooldown = urgentRegroup ? ALERT_CHECK_INTERVAL : CHECK_INTERVAL;
    }

    static boolean shouldFollowOwnerForTest(double squaredDistanceToOwner) {
        return squaredDistanceToOwner > NIGHT_FOLLOW_DISTANCE * NIGHT_FOLLOW_DISTANCE;
    }

    private static boolean shouldFollowOwner(CompanionEntity companion, double squaredDistanceToOwner) {
        double effectiveDistance = companion == null
            ? NIGHT_FOLLOW_DISTANCE
            : CompanionFollowOwnerGoal.effectiveFollowDistance(companion, true);
        return squaredDistanceToOwner > effectiveDistance * effectiveDistance;
    }

    private static boolean shouldForceRegroup(CompanionEntity companion) {
        if (companion == null) {
            return false;
        }
        String summary = companion.getBehaviorSettings().getLastWorkCycleSummary();
        EmotionState emotion = companion.getEmotionController().getCurrent();
        double confidence = companion.getConfidenceTracker().getConfidence();
        return summary.startsWith(CREEPER_ALERT_PREFIX)
            || emotion == EmotionState.AFRAID
            || (emotion == EmotionState.ALERT && confidence <= 0.5D);
    }

    static String summaryCodeForTest(boolean followingOwner) {
        return followingOwner ? "night_safety:follow_owner" : "night_safety:hold_near_owner";
    }

    private static double squaredDistanceTo(CompanionEntity companion, BlockPos target) {
        return companion.squaredDistanceTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D);
    }
}
