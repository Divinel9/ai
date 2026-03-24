package dev.aicompanion.mod.entity;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.confidence.ConfidenceBehaviorModifier;
import dev.aicompanion.mod.ai.emotion.EmotionSpeedModifier;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.PathfindingEngine;
import dev.aicompanion.mod.ai.personality.PersonalityRiskThreshold;
import dev.aicompanion.mod.ai.personality.PersonalityType;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import java.util.EnumSet;
import java.util.ArrayList;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.block.BlockState;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import java.util.Optional;

public final class CompanionFollowOwnerGoal extends Goal {
    private final CompanionEntity companion;
    private static final double REPATH_DISTANCE_SQ = 9.0D;
    private static final double LONG_REROUTE_DISTANCE_SQ = 196.0D;
    private static final double SPRINT_CATCH_UP_DISTANCE_SQ = 400.0D;
    private static final double STOP_SPRINT_DISTANCE_SQ = 25.0D;
    private static final double TOO_FAR_DISTANCE_SQ = 2500.0D;
    private static final double OFFSET_CONTINUE_DISTANCE_SQ = 2.25D;
    private static final double OFFSET_START_DISTANCE_SQ = 4.0D;
    private static final int RECOVERY_FAILED_PATH_TICKS = 30;
    private static final int REROUTE_HORIZONTAL_RADIUS = 3;
    private static final String MOVEMENT_SEARCHING_OWNER_KEY = "movement.searching_owner";
    private static final String MOVEMENT_TOO_FAR_KEY = "movement.too_far";
    private static final String DIRECTION_LEFT = "left";
    private static final String DIRECTION_RIGHT = "right";
    private static final String DIRECTION_BACK = "back";
    private static final String MODIFIER_FAST = "modifier.fast";
    private static final String MODIFIER_SLOW = "modifier.slow";
    private static final String MODIFIER_CAREFUL = "modifier.careful";
    private static final double FAST_SPEED_MULTIPLIER = 1.2D;
    private static final double SLOW_SPEED_MULTIPLIER = 0.9D;
    private static final double CAREFUL_SPEED_MULTIPLIER = 0.85D;
    private static final double EMOTION_SPEED_BLEND = 0.6D;
    private static final double CONFIDENCE_SPEED_BLEND = 0.4D;
    private static final double MASTERY_SPEED_BLEND = 0.2D;
    private static final double MIN_RUNTIME_SPEED_MULTIPLIER = 0.65D;
    private static final double MAX_RUNTIME_SPEED_MULTIPLIER = 1.65D;
    private static final double AFRAID_FOLLOW_DISTANCE_MULTIPLIER = 0.82D;
    private static final double ALERT_FOLLOW_DISTANCE_MULTIPLIER = 0.9D;
    private static final double TIRED_FOLLOW_DISTANCE_MULTIPLIER = 0.95D;
    private static final double EXCITED_FOLLOW_DISTANCE_MULTIPLIER = 1.08D;
    private static final double BRAVE_FOLLOW_DISTANCE_MULTIPLIER = 1.1D;
    private static final double CAUTIOUS_FOLLOW_DISTANCE_MULTIPLIER = 0.88D;
    private static final double LOYAL_FOLLOW_DISTANCE_MULTIPLIER = 0.92D;
    private static final double LOW_CONFIDENCE_FOLLOW_DISTANCE_MULTIPLIER = 0.92D;
    private static final double HIGH_CONFIDENCE_FOLLOW_DISTANCE_MULTIPLIER = 1.06D;
    private static final double SAFETY_BIAS_FOLLOW_DISTANCE_MULTIPLIER = 0.85D;
    private static final double MIN_EFFECTIVE_FOLLOW_DISTANCE = 2.0D;
    private static final double MAX_EFFECTIVE_FOLLOW_DISTANCE = 8.0D;
    private static final EmotionSpeedModifier EMOTION_SPEED_MODIFIER = new EmotionSpeedModifier();
    private static final ConfidenceBehaviorModifier CONFIDENCE_BEHAVIOR_MODIFIER = new ConfidenceBehaviorModifier();
    private static final PersonalityRiskThreshold PERSONALITY_RISK_THRESHOLD = new PersonalityRiskThreshold();
    private final double speed;
    private ServerPlayerEntity owner;
    private int updateCountdownTicks;
    private int failedPathTicks;

    public CompanionFollowOwnerGoal(CompanionEntity companion, double speed) {
        this.companion = companion;
        this.speed = speed;
        this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    @Override
    public boolean canStart() {
        if (this.companion.isInFirstContactSequence()) {
            return false;
        }
        if (this.companion.getBehaviorSettings().getCurrentDirective() != CompanionDirective.FOLLOW_PLAYER) {
            return false;
        }

        this.owner = this.companion.getOwnerPlayer();
        if (this.owner == null || this.owner.isSpectator()) {
            return false;
        }

        // Don't try to pathfind if owner is in a different dimension
        if (this.owner.getWorld() != this.companion.getWorld()) {
            return false;
        }

        Optional<BlockPos> followTarget = desiredFollowTarget();
        if (followTarget.isPresent()) {
            return squaredDistanceTo(followTarget.get()) > OFFSET_START_DISTANCE_SQ;
        }
        return this.companion.squaredDistanceTo(this.owner) > square(effectiveFollowDistance(this.companion, false));
    }

    @Override
    public boolean shouldContinue() {
        Optional<BlockPos> followTarget = desiredFollowTarget();
        return this.owner != null
            && this.companion.getBehaviorSettings().getCurrentDirective() == CompanionDirective.FOLLOW_PLAYER
            && !this.companion.getNavigation().isIdle()
            && (followTarget.isPresent()
                ? squaredDistanceTo(followTarget.get()) > OFFSET_CONTINUE_DISTANCE_SQ
                : this.companion.squaredDistanceTo(this.owner) > square(Math.max(1.5D, effectiveFollowDistance(this.companion, false) - 1.0D)));
    }

    @Override
    public void start() {
        this.updateCountdownTicks = 0;
        this.failedPathTicks = 0;
    }

    @Override
    public void stop() {
        this.owner = null;
        this.failedPathTicks = 0;
        this.companion.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (this.owner == null) {
            return;
        }

        this.companion.getLookControl().lookAt(this.owner, 20.0F, (float) this.companion.getMaxLookPitchChange());
        Optional<BlockPos> followTarget = desiredFollowTarget();
        double distanceSq = followTarget.isPresent() ? squaredDistanceTo(followTarget.get()) : this.companion.squaredDistanceTo(this.owner);
        if (!this.companion.canSee(this.owner) && distanceSq >= 64.0D) {
            emitFollowReply(MOVEMENT_SEARCHING_OWNER_KEY, "movement:searching_owner");
        } else if (distanceSq >= TOO_FAR_DISTANCE_SQ) {
            emitFollowReply(MOVEMENT_TOO_FAR_KEY, "movement:too_far");
        }
        if (shouldAttemptRecoveryReroute(distanceSq, this.failedPathTicks)) {
            if (startRecoveryMove(followTarget, true)) {
                this.failedPathTicks = 0;
                this.updateCountdownTicks = 10;
                return;
            }
        }

        if (--this.updateCountdownTicks > 0 && !this.companion.getNavigation().isIdle()) {
            return;
        }

        this.updateCountdownTicks = distanceSq > REPATH_DISTANCE_SQ ? 5 : 10;
        boolean started = startRecoveryMove(followTarget, false);
        if (started) {
            this.failedPathTicks = 0;
            return;
        }

        this.failedPathTicks += this.updateCountdownTicks;
        if (distanceSq >= LONG_REROUTE_DISTANCE_SQ && startRecoveryMove(followTarget, true)) {
            this.failedPathTicks = 0;
        }
    }

    static boolean shouldAttemptRecoveryReroute(double distanceSq, int failedPathTicks) {
        return distanceSq >= LONG_REROUTE_DISTANCE_SQ || failedPathTicks >= RECOVERY_FAILED_PATH_TICKS;
    }

    private boolean startRecoveryMove(Optional<BlockPos> followTarget, boolean rerouteSweep) {
        if (this.owner == null) {
            return false;
        }
        double speed = followSpeed();
        if (followTarget.isPresent() && startMovingToBlock(followTarget.get(), speed)) {
            return true;
        }
        if (this.companion.getCompanionBrain().getPathfindingEngine().start(
            this.companion,
            new PathfindingEngine.NavigationRequest(this.owner.getBlockPos(), speed, true, true, true, false, "follow_owner_direct")
        )) {
            return true;
        }
        if (!rerouteSweep) {
            return false;
        }
        for (BlockPos candidate : recoveryCandidates(followTarget.orElse(this.owner.getBlockPos()))) {
            if (startMovingToBlock(candidate, speed)) {
                return true;
            }
        }
        this.companion.getBehaviorSettings().setLastWorkCycleSummary("follow_recovery:reroute:stationary=" + this.failedPathTicks);
        return false;
    }

    private boolean startMovingToBlock(BlockPos candidate, double speed) {
        if (!isPathingCandidate(candidate)) {
            return false;
        }
        return this.companion.getCompanionBrain().getPathfindingEngine().start(
            this.companion,
            new PathfindingEngine.NavigationRequest(candidate, speed, true, true, true, false, "follow_owner")
        );
    }

    private Iterable<BlockPos> recoveryCandidates(BlockPos center) {
        java.util.List<BlockPos> candidates = new ArrayList<>();
        candidates.add(center.toImmutable());
        for (int radius = 1; radius <= REROUTE_HORIZONTAL_RADIUS; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) != radius && Math.abs(dz) != radius) {
                        continue;
                    }
                    candidates.add(center.add(dx, 0, dz).toImmutable());
                    candidates.add(center.add(dx, 1, dz).toImmutable());
                    candidates.add(center.add(dx, -1, dz).toImmutable());
                }
            }
        }
        return candidates;
    }

    private boolean isPathingCandidate(BlockPos candidate) {
        BlockState feet = this.companion.getWorld().getBlockState(candidate);
        BlockState head = this.companion.getWorld().getBlockState(candidate.up());
        BlockState ground = this.companion.getWorld().getBlockState(candidate.down());
        return !feet.blocksMovement()
            && !head.blocksMovement()
            && ground.blocksMovement();
    }

    private static double square(double value) {
        return value * value;
    }

    private Optional<BlockPos> desiredFollowTarget() {
        if (this.owner == null) {
            return Optional.empty();
        }
        return resolveFollowTarget(
            this.owner.getBlockPos(),
            this.owner.getHorizontalFacing(),
            this.companion.getBehaviorSettings().getRequestedMovementDirection(),
            effectiveFollowDistance(this.companion, false)
        );
    }

    public static Optional<BlockPos> resolveFollowTarget(BlockPos origin, Direction facing, String movementDirection, double desiredDistance) {
        if (origin == null || facing == null || movementDirection == null || movementDirection.isBlank()) {
            return Optional.empty();
        }
        int offsetDistance = Math.max(2, (int) Math.round(Math.max(2.0D, desiredDistance - 1.0D)));
        return switch (movementDirection) {
            case DIRECTION_LEFT -> Optional.of(origin.offset(facing.rotateYCounterclockwise(), offsetDistance).toImmutable());
            case DIRECTION_RIGHT -> Optional.of(origin.offset(facing.rotateYClockwise(), offsetDistance).toImmutable());
            case DIRECTION_BACK -> Optional.of(origin.offset(facing.getOpposite(), offsetDistance).toImmutable());
            default -> Optional.empty();
        };
    }

    public static Optional<BlockPos> resolveFollowTarget(CompanionEntity companion, BlockPos origin, Direction facing, boolean safetyBias) {
        if (companion == null) {
            return Optional.empty();
        }
        return resolveFollowTarget(
            origin,
            facing,
            companion.getBehaviorSettings().getRequestedMovementDirection(),
            effectiveFollowDistance(companion, safetyBias)
        );
    }

    private double squaredDistanceTo(BlockPos target) {
        return this.companion.squaredDistanceTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D);
    }

    private double followSpeed() {
        double base = this.speed * runtimeMovementSpeedMultiplier(this.companion);
        double distanceSq = this.owner == null ? 0.0D : this.companion.squaredDistanceTo(this.owner);
        boolean ownerSprint = this.owner != null && this.owner.isSprinting();
        boolean catchUpSprint = distanceSq >= SPRINT_CATCH_UP_DISTANCE_SQ;
        if (this.companion.canSprint() && (ownerSprint || catchUpSprint) && distanceSq > STOP_SPRINT_DISTANCE_SQ) {
            this.companion.setSprinting(true);
            return base * 1.3D;
        }
        this.companion.setSprinting(false);
        return base;
    }

    public static double movementSpeedMultiplier(String modifier) {
        return switch (modifier) {
            case MODIFIER_FAST -> FAST_SPEED_MULTIPLIER;
            case MODIFIER_SLOW -> SLOW_SPEED_MULTIPLIER;
            case MODIFIER_CAREFUL -> CAREFUL_SPEED_MULTIPLIER;
            default -> 1.0D;
        };
    }

    public static double runtimeMovementSpeedMultiplier(CompanionEntity companion) {
        if (companion == null) {
            return 1.0D;
        }
        double requested = movementSpeedMultiplier(companion.getBehaviorSettings().getRequestedMovementModifier());
        double emotion = blendedMultiplier(
            EMOTION_SPEED_MODIFIER.getAdjustedMultiplier(
                companion.getEmotionController().getCurrent(),
                companion.getEmotionController().getIntensity()
            ),
            EMOTION_SPEED_BLEND
        );
        double confidence = blendedMultiplier(
            inverseDelayMultiplier(companion.getConfidenceTracker().getConfidence()),
            CONFIDENCE_SPEED_BLEND
        );
        double mastery = blendedMultiplier(
            CONFIDENCE_BEHAVIOR_MODIFIER.getMasterySpeedMultiplier(companion.getMasteryTracker().getLevel("movement").name()),
            MASTERY_SPEED_BLEND
        );
        return clamp(requested * emotion * confidence * mastery, MIN_RUNTIME_SPEED_MULTIPLIER, MAX_RUNTIME_SPEED_MULTIPLIER);
    }

    public static double effectiveFollowDistance(CompanionEntity companion, boolean safetyBias) {
        if (companion == null) {
            return MIN_EFFECTIVE_FOLLOW_DISTANCE;
        }
        double baseDistance = Math.max(MIN_EFFECTIVE_FOLLOW_DISTANCE, companion.getDesiredFollowDistance());
        double multiplier = personalityFollowDistanceMultiplier(companion.getOperationalPersonalityType())
            * emotionFollowDistanceMultiplier(companion.getEmotionController().getCurrent())
            * confidenceFollowDistanceMultiplier(companion.getConfidenceTracker().getConfidence());
        if (safetyBias) {
            multiplier *= safetyBiasFollowDistanceMultiplier(companion.getOperationalPersonalityType());
        }
        return clamp(baseDistance * multiplier, MIN_EFFECTIVE_FOLLOW_DISTANCE, MAX_EFFECTIVE_FOLLOW_DISTANCE);
    }

    private static double inverseDelayMultiplier(double confidence) {
        return 1.0D / Math.max(0.5D, CONFIDENCE_BEHAVIOR_MODIFIER.getActionDelayMultiplier(confidence));
    }

    private static double blendedMultiplier(double value, double blend) {
        return 1.0D + ((value - 1.0D) * Math.max(0.0D, blend));
    }

    private static double personalityFollowDistanceMultiplier(PersonalityType personalityType) {
        return switch (personalityType == null ? PersonalityType.CURIOUS : personalityType) {
            case BRAVE -> BRAVE_FOLLOW_DISTANCE_MULTIPLIER;
            case CAUTIOUS -> CAUTIOUS_FOLLOW_DISTANCE_MULTIPLIER;
            case LOYAL -> LOYAL_FOLLOW_DISTANCE_MULTIPLIER;
            case CURIOUS -> 1.0D;
        };
    }

    private static double emotionFollowDistanceMultiplier(EmotionState emotionState) {
        return switch (emotionState == null ? EmotionState.CALM : emotionState) {
            case AFRAID -> AFRAID_FOLLOW_DISTANCE_MULTIPLIER;
            case ALERT -> ALERT_FOLLOW_DISTANCE_MULTIPLIER;
            case TIRED -> TIRED_FOLLOW_DISTANCE_MULTIPLIER;
            case EXCITED -> EXCITED_FOLLOW_DISTANCE_MULTIPLIER;
            default -> 1.0D;
        };
    }

    private static double confidenceFollowDistanceMultiplier(double confidence) {
        if (confidence <= 0.3D) {
            return LOW_CONFIDENCE_FOLLOW_DISTANCE_MULTIPLIER;
        }
        if (confidence >= 0.8D) {
            return HIGH_CONFIDENCE_FOLLOW_DISTANCE_MULTIPLIER;
        }
        return 1.0D;
    }

    private static double safetyBiasFollowDistanceMultiplier(PersonalityType personalityType) {
        int dangerDistance = PERSONALITY_RISK_THRESHOLD.getDangerBlockDistance(personalityType);
        return dangerDistance <= 4
            ? 1.0D
            : SAFETY_BIAS_FOLLOW_DISTANCE_MULTIPLIER;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    /**
     * Returns true if the companion should attempt an emergency teleport to the owner.
     * Triggers when the squared distance is very large, or when moderate distance
     * is combined with repeated path failures.
     */
    public static boolean shouldAttemptEmergencyTeleport(double distanceSq, int pathFailures) {
        if (distanceSq >= LONG_REROUTE_DISTANCE_SQ) {
            return true;
        }
        return distanceSq >= 64.0D && pathFailures >= 25;
    }

    private void emitFollowReply(String templateKey, String summaryTag) {
        if (this.owner == null || templateKey == null || templateKey.isBlank()) {
            return;
        }
        if (summaryTag != null && summaryTag.equals(this.companion.getBehaviorSettings().getLastWorkCycleSummary())) {
            return;
        }
        String reply = ResponseTemplateLoader.get(templateKey, "");
        if (reply.isBlank()) {
            return;
        }
        this.companion.getBehaviorSettings().setLastDialogueReply(reply);
        if (summaryTag != null && !summaryTag.isBlank()) {
            this.companion.getBehaviorSettings().setLastWorkCycleSummary(summaryTag);
        }
        if (this.companion.getBehaviorSettings().isSubtitleRepliesEnabled()
                && !dev.aicompanion.mod.util.StatusCodeBuilder.isStatusCode(reply)) {
            this.owner.sendMessage(Text.literal("<" + this.companion.getDisplayName().getString() + "> " + reply), false);
        }
        if (this.companion.getBehaviorSettings().isVoiceRepliesEnabled()) {
            AiCompanionMod.VOICE_SYSTEM.queueReply(this.companion, this.owner, reply, true);
        }
    }
}
