package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.PersonalityType;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.gather.safety.CliffSafetyChecker;
import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class CliffHesitation {
    static final int CLIFF_HEIGHT_THRESHOLD = 4;
    static final int HESITATION_TICKS = 10;
    static final int SCAN_DISTANCE = 2;
    static final double CAUTIOUS_HESITATION_MULTIPLIER = 2.0D;
    static final double FEAR_INCREASE = 0.1D;
    private static final int FLOOR_SCAN_DEPTH = 12;
    private static final long RECHECK_COOLDOWN_TICKS = 20L;
    private static final double DETOUR_SPEED = 0.95D;

    private long hesitationUntilTick = -1L;
    private long lastTriggerTick = -RECHECK_COOLDOWN_TICKS;
    private BlockPos detourTarget;
    private String lastStatusCode = "";

    public void tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        long currentTick = companion.getWorld().getTime();
        if (this.hesitationUntilTick >= currentTick) {
            maintainHesitation(companion, currentTick);
            return;
        }
        if (this.hesitationUntilTick >= 0L && currentTick > this.hesitationUntilTick) {
            finishHesitation(companion);
        }
        if (currentTick - this.lastTriggerTick < RECHECK_COOLDOWN_TICKS || companion.getNavigation().isIdle()) {
            return;
        }
        Optional<DetectedCliff> cliff = detectCliff(companion);
        if (cliff.isEmpty()) {
            return;
        }
        this.lastTriggerTick = currentTick;
        this.hesitationUntilTick = currentTick + hesitationTicks(companion);
        this.detourTarget = findDetour(companion, cliff.get().samplePos());
        this.lastStatusCode = "observation:cliff_hesitation:drop=" + cliff.get().dropHeight()
            + ":detour=" + (this.detourTarget == null ? 0 : 1);
        companion.getNavigation().stop();
        companion.setVelocity(0.0D, companion.getVelocity().y, 0.0D);
        companion.getBehaviorSettings().setLastWorkCycleSummary(this.lastStatusCode);
        companion.getBehaviorSettings().setLastDialogueContextSummary(this.lastStatusCode);
        companion.getEmotionController().requestTransition(EmotionState.AFRAID, "cliff_hesitate", currentTick);
        companion.getEmotionController().setIntensity((float) Math.max((double) companion.getEmotionController().getIntensity(), FEAR_INCREASE));
    }

    public String lastStatusCode() {
        return this.lastStatusCode;
    }

    Optional<DetectedCliff> detectCliff(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return Optional.empty();
        }
        DirectionVector forward = forward(companion);
        if (forward.isZero()) {
            return Optional.empty();
        }
        BlockPos center = companion.getBlockPos();
        for (int step = 1; step <= SCAN_DISTANCE; step++) {
            BlockPos sample = center.add(forward.x() * step, 0, forward.z() * step);
            CliffSafetyChecker.CliffAssessment assessment = CliffSafetyChecker.checkCliff(sample, pos -> floorY(companion.getWorld(), pos));
            if (assessment.caution() && assessment.dropHeight() >= CLIFF_HEIGHT_THRESHOLD) {
                return Optional.of(new DetectedCliff(sample.toImmutable(), assessment.dropHeight()));
            }
        }
        return Optional.empty();
    }

    void hesitateAndDetour(CompanionEntity companion, BlockPos detour) {
        if (companion == null) {
            return;
        }
        companion.getNavigation().stop();
        companion.setVelocity(0.0D, companion.getVelocity().y, 0.0D);
        if (detour != null) {
            companion.getNavigation().startMovingTo(detour.getX() + 0.5D, detour.getY(), detour.getZ() + 0.5D, DETOUR_SPEED);
        }
    }

    private void maintainHesitation(CompanionEntity companion, long currentTick) {
        companion.getBehaviorSettings().setLastWorkCycleSummary(this.lastStatusCode);
        companion.getBehaviorSettings().setLastDialogueContextSummary(this.lastStatusCode);
        if (this.detourTarget == null || currentTick + 2L < this.hesitationUntilTick) {
            companion.getNavigation().stop();
            companion.setVelocity(0.0D, companion.getVelocity().y, 0.0D);
            return;
        }
        hesitateAndDetour(companion, this.detourTarget);
    }

    private void finishHesitation(CompanionEntity companion) {
        if (this.detourTarget != null) {
            companion.getNavigation().startMovingTo(this.detourTarget.getX() + 0.5D, this.detourTarget.getY(), this.detourTarget.getZ() + 0.5D, DETOUR_SPEED);
        }
        this.hesitationUntilTick = -1L;
        this.detourTarget = null;
    }

    private int hesitationTicks(CompanionEntity companion) {
        int base = HESITATION_TICKS;
        PersonalityType personality = companion.getOperationalPersonalityType();
        if (personality == PersonalityType.CAUTIOUS) {
            return (int) Math.round(base * CAUTIOUS_HESITATION_MULTIPLIER);
        }
        return base;
    }

    private BlockPos findDetour(CompanionEntity companion, BlockPos hazard) {
        DirectionVector forward = forward(companion);
        DirectionVector left = new DirectionVector(-forward.z(), forward.x());
        DirectionVector right = new DirectionVector(forward.z(), -forward.x());
        return chooseSafeCandidate(companion, hazard, left).or(() -> chooseSafeCandidate(companion, hazard, right)).orElse(null);
    }

    private Optional<BlockPos> chooseSafeCandidate(CompanionEntity companion, BlockPos hazard, DirectionVector side) {
        World world = companion.getWorld();
        BlockPos base = companion.getBlockPos();
        for (int offset = 1; offset <= 2; offset++) {
            BlockPos candidate = base.add(side.x() * offset, 0, side.z() * offset);
            if (!hasHeadroom(world, candidate) || !hasSupport(world, candidate)) {
                continue;
            }
            CliffSafetyChecker.CliffAssessment assessment = CliffSafetyChecker.checkCliff(candidate, pos -> floorY(world, pos));
            if (!assessment.caution() || assessment.dropHeight() < CLIFF_HEIGHT_THRESHOLD) {
                return Optional.of(candidate.toImmutable());
            }
        }
        if (hasHeadroom(world, hazard) && hasSupport(world, hazard)) {
            return Optional.of(hazard.toImmutable());
        }
        return Optional.empty();
    }

    private static boolean hasHeadroom(World world, BlockPos pos) {
        BlockState feet = world.getBlockState(pos);
        BlockState head = world.getBlockState(pos.up());
        return !feet.blocksMovement() && !head.blocksMovement();
    }

    private static boolean hasSupport(World world, BlockPos pos) {
        return world.getBlockState(pos.down()).blocksMovement();
    }

    private int floorY(World world, BlockPos pos) {
        int bottomY = world.getBottomY();
        int startY = Math.min(pos.getY() - 1, world.getTopYInclusive());
        for (int y = startY; y >= Math.max(bottomY, pos.getY() - FLOOR_SCAN_DEPTH); y--) {
            BlockPos candidate = new BlockPos(pos.getX(), y, pos.getZ());
            if (world.getBlockState(candidate).blocksMovement()) {
                return y + 1;
            }
        }
        return bottomY;
    }

    private static DirectionVector forward(CompanionEntity companion) {
        double yawRadians = Math.toRadians(companion.getYaw());
        int x = (int) Math.round(-Math.sin(yawRadians));
        int z = (int) Math.round(Math.cos(yawRadians));
        return new DirectionVector(x, z);
    }

    record DetectedCliff(BlockPos samplePos, int dropHeight) {
    }

    record DirectionVector(int x, int z) {
        boolean isZero() {
            return this.x == 0 && this.z == 0;
        }
    }
}
