package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.PersonalityIdleBehavior;
import dev.aicompanion.mod.dialogue.HumorInjector;
import dev.aicompanion.mod.dialogue.MonologueGenerator;
import dev.aicompanion.mod.entity.CompanionFollowOwnerGoal;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Optional;
import java.util.Random;

public final class IdleBehaviorController {

    static final int LOOK_AROUND_INTERVAL_MIN = 40;
    static final int LOOK_AROUND_INTERVAL_MAX = 120;
    static final int WANDER_INTERVAL_MIN = 200;
    static final int WANDER_INTERVAL_MAX = 600;
    static final double WANDER_RADIUS = 6.0;
    static final int IDLE_CURIOSITY_THRESHOLD = 400;
    static final float YAW_DELTA_RANGE = 45.0F;
    static final float PITCH_RANGE = 15.0F;
    private static final double WANDER_SPEED = 0.6;
    private static final double NIGHT_LOOK_FREQUENCY_MULTIPLIER = 0.5;

    private int lookAroundCooldown;
    private int wanderCooldown;
    private int totalIdleTicks;
    private final Random random;
    private final IdleMonologueScheduler monologueScheduler = new IdleMonologueScheduler();
    private final PersonalityIdleBehavior personalityIdleBehavior = new PersonalityIdleBehavior();
    private final MonologueGenerator monologueGenerator = new MonologueGenerator();

    public IdleBehaviorController() {
        this(new Random());
    }

    IdleBehaviorController(Random random) {
        this.random = random;
        this.lookAroundCooldown = nextLookAroundInterval(false);
        this.wanderCooldown = nextWanderInterval(null);
    }

    public void tick(CompanionEntity companion) {
        totalIdleTicks++;

        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        boolean night = snapshot != null && snapshot.isNight();

        lookAroundCooldown--;
        if (lookAroundCooldown <= 0) {
            lookAround(companion);
            lookAroundCooldown = nextLookAroundInterval(night);
        }

        wanderCooldown--;
        if (wanderCooldown <= 0) {
            wander(companion);
            wanderCooldown = nextWanderInterval(companion);
        }

        if (totalIdleTicks >= IDLE_CURIOSITY_THRESHOLD) {
            curiosityBehavior(companion);
        }
    }

    public void reset() {
        totalIdleTicks = 0;
    }

    int getTotalIdleTicks() {
        return totalIdleTicks;
    }

    int getLookAroundCooldown() {
        return lookAroundCooldown;
    }

    int getWanderCooldown() {
        return wanderCooldown;
    }

    private void lookAround(CompanionEntity companion) {
        float yawDelta = (random.nextFloat() * 2.0F - 1.0F) * YAW_DELTA_RANGE;
        float pitch = (random.nextFloat() * 2.0F - 1.0F) * PITCH_RANGE;
        companion.setYaw(companion.getYaw() + yawDelta);
        companion.setPitch(pitch);
    }

    private void wander(CompanionEntity companion) {
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        EmotionState emotionState = companion.getEmotionController().getCurrent();
        dev.aicompanion.mod.ai.personality.PersonalityType personality = companion.getOperationalPersonalityType();
        if (shouldReturnTowardOwner(
            snapshot == null ? Double.POSITIVE_INFINITY : snapshot.ownerDistance(),
            this.personalityIdleBehavior.getMaxPlayerDistance(personality),
            snapshot != null && snapshot.ownerVisible())
        ) {
            net.minecraft.server.network.ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner != null) {
                returnTowardOwnerFormation(companion, owner, computeWanderSpeed(emotionState));
                return;
            }
        }
        double rangeMultiplier = this.personalityIdleBehavior.getExploreRangeMultiplier(personality);
        double angle = random.nextDouble() * 2.0 * Math.PI;
        double baseRadius = computeWanderRadius(emotionState);
        double radius = (baseRadius * 0.5 + random.nextDouble() * baseRadius * 0.5) * rangeMultiplier;
        double targetX = companion.getX() + Math.cos(angle) * radius;
        double targetZ = companion.getZ() + Math.sin(angle) * radius;
        int targetY = companion.getWorld().getTopY(
                net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                (int) targetX,
                (int) targetZ
        );
        EntityNavigation navigation = companion.getNavigation();
        navigation.startMovingTo(targetX, targetY, targetZ, computeWanderSpeed(emotionState));
    }

    private void curiosityBehavior(CompanionEntity companion) {
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        if (snapshot == null) {
            return;
        }

        if (snapshot.nearestPassiveAnimalPos().isPresent()) {
            BlockPos animalPos = snapshot.nearestPassiveAnimalPos().get();
            companion.getNavigation().startMovingTo(
                    animalPos.getX() + 0.5, animalPos.getY(), animalPos.getZ() + 0.5, WANDER_SPEED);
            return;
        }

        if (snapshot.ownerDistance() > 3.0 && snapshot.ownerDistance() < 16.0 && snapshot.ownerVisible()) {
            ServerPlayerLookTarget(companion, snapshot);
            return;
        }

        if (snapshot.nearestWorkstationPos().isPresent()) {
            BlockPos workstationPos = snapshot.nearestWorkstationPos().get();
            float yaw = lookToward(companion, workstationPos);
            companion.setYaw(yaw);
        }
    }

    private void ServerPlayerLookTarget(CompanionEntity companion, CompanionPerceptionSnapshot snapshot) {
        net.minecraft.server.network.ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner != null) {
            float yaw = lookToward(companion, owner.getBlockPos());
            companion.setYaw(yaw);
        }
    }

    private float lookToward(CompanionEntity companion, BlockPos target) {
        double dx = target.getX() + 0.5 - companion.getX();
        double dz = target.getZ() + 0.5 - companion.getZ();
        return (float) (Math.toDegrees(Math.atan2(-dx, dz)));
    }

    int nextLookAroundInterval(boolean night) {
        int base = LOOK_AROUND_INTERVAL_MIN + random.nextInt(LOOK_AROUND_INTERVAL_MAX - LOOK_AROUND_INTERVAL_MIN + 1);
        if (night) {
            base = (int) (base * NIGHT_LOOK_FREQUENCY_MULTIPLIER);
        }
        return Math.max(1, base);
    }

    int nextWanderInterval() {
        return nextWanderInterval(null);
    }

    int nextWanderInterval(CompanionEntity companion) {
        int base = WANDER_INTERVAL_MIN + random.nextInt(WANDER_INTERVAL_MAX - WANDER_INTERVAL_MIN + 1);
        if (companion == null) {
            return base;
        }
        dev.aicompanion.mod.ai.personality.PersonalityType personality = companion.getOperationalPersonalityType();
        double multiplier = 1.0D / this.personalityIdleBehavior.getWanderFrequencyMultiplier(personality);
        int pauseTicks = this.personalityIdleBehavior.getNewAreaPauseTicks(personality);
        return adjustWanderInterval(base, multiplier, pauseTicks, companion.getEmotionController().getCurrent());
    }

    java.util.Optional<String> tryScheduleMonologue(long currentTick, boolean inConversation, boolean inCombat) {
        if (IdleMonologueScheduler.isSuppressed(inConversation, inCombat)) {
            return java.util.Optional.empty();
        }
        return this.monologueScheduler.tryScheduleMonologue(currentTick, this.random)
            .map(ignored -> composeIdleMonologue((int) currentTick, HumorInjector.isAppropriate(inCombat, false) && HumorInjector.shouldInjectHumor(this.random)));
    }

    static int adjustWanderInterval(int baseInterval, double frequencyMultiplier, int pauseTicks, EmotionState emotionState) {
        double emotionMultiplier = emotionState == EmotionState.BORED ? 0.85D
            : emotionState == EmotionState.AFRAID ? 1.2D
            : 1.0D;
        return Math.max(1, (int) Math.round((baseInterval * frequencyMultiplier * emotionMultiplier) + Math.max(0, pauseTicks)));
    }

    static boolean shouldReturnTowardOwner(double ownerDistance, double maxDistance, boolean ownerVisible) {
        return ownerVisible
            && maxDistance > 0.0D
            && ownerDistance > maxDistance;
    }

    private void returnTowardOwnerFormation(
        CompanionEntity companion,
        net.minecraft.server.network.ServerPlayerEntity owner,
        double baseSpeed
    ) {
        double speed = baseSpeed * CompanionFollowOwnerGoal.runtimeMovementSpeedMultiplier(companion);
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
        companion.getNavigation().startMovingTo(owner, speed);
    }

    static String composeIdleMonologue(int seed, boolean injectHumor) {
        MonologueGenerator generator = new MonologueGenerator();
        String monologue = generator.getIdleMonologue(seed);
        if (!injectHumor) {
            return monologue;
        }
        int humorVariant = Math.floorMod(new Random(seed).nextInt(), 5) + 1;
        return monologue + "|dialogue:humor:variant_" + humorVariant;
    }

    static double computeWanderSpeed(EmotionState emotionState) {
        return WanderVarianceController.computeWanderSpeed(emotionState);
    }

    static double computeWanderRadius(EmotionState emotionState) {
        return WanderVarianceController.computeWanderRadius(emotionState);
    }
}
