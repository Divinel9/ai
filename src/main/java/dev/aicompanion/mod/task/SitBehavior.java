package dev.aicompanion.mod.task;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.entity.EntityPose;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class SitBehavior {
    static final int SIT_SEARCH_RANGE = 4;
    static final int CAMPFIRE_SIT_RANGE = 5;
    static final int STAND_UP_DELAY = 10;
    private static final long AUTO_SIT_DURATION_TICKS = 100L;
    private static final double SIT_APPROACH_SPEED = 0.8D;

    private boolean autoSitting;
    private BlockPos seatTarget;
    private long sitUntilTick = -1L;
    private long standUpAtTick = -1L;
    private String lastStatusCode = "";

    public void tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        long currentTick = companion.getWorld().getTime();
        if (this.autoSitting && this.standUpAtTick < 0L && shouldStand(companion, currentTick)) {
            this.standUpAtTick = currentTick + STAND_UP_DELAY;
        }
        if (this.autoSitting && this.standUpAtTick >= 0L && currentTick >= this.standUpAtTick) {
            stand(companion);
            return;
        }
        if (this.autoSitting) {
            maintainSit(companion);
            return;
        }
        if (!shouldStart(companion, currentTick)) {
            return;
        }
        Optional<BlockPos> seat = findSeatBlock(companion);
        if (seat.isEmpty()) {
            return;
        }
        this.seatTarget = seat.get();
        double distance = Math.sqrt(companion.getBlockPos().getSquaredDistance(this.seatTarget));
        this.lastStatusCode = "task:sit:phase=" + (distance <= 1.5D ? "sit" : "approach") + ":seat="
            + this.seatTarget.getX() + "," + this.seatTarget.getY() + "," + this.seatTarget.getZ();
        companion.getBehaviorSettings().setLastWorkCycleSummary(this.lastStatusCode);
        companion.getBehaviorSettings().setLastDialogueContextSummary(this.lastStatusCode);
        if (distance > 1.5D) {
            companion.getNavigation().startMovingTo(this.seatTarget.getX() + 0.5D, this.seatTarget.getY(), this.seatTarget.getZ() + 0.5D, SIT_APPROACH_SPEED);
            return;
        }
        sit(companion, currentTick);
    }

    public String lastStatusCode() {
        return this.lastStatusCode;
    }

    Optional<BlockPos> findSeatBlock(CompanionEntity companion) {
        World world = companion.getWorld();
        BlockPos center = companion.getBlockPos();
        for (BlockPos candidate : BlockPos.iterateOutwards(center, SIT_SEARCH_RANGE, 1, SIT_SEARCH_RANGE)) {
            BlockState state = world.getBlockState(candidate);
            if (!(state.getBlock() instanceof StairsBlock) && !(state.getBlock() instanceof CampfireBlock)) {
                continue;
            }
            for (BlockPos standPos : standingSpots(candidate)) {
                if (center.getSquaredDistance(standPos) > (double) (CAMPFIRE_SIT_RANGE * CAMPFIRE_SIT_RANGE)) {
                    continue;
                }
                if (canStandAt(world, standPos)) {
                    return Optional.of(standPos.toImmutable());
                }
            }
        }
        return Optional.empty();
    }

    void sit(CompanionEntity companion, long currentTick) {
        this.autoSitting = true;
        this.sitUntilTick = currentTick + AUTO_SIT_DURATION_TICKS;
        this.standUpAtTick = -1L;
        companion.getSitController().sit();
        companion.setPose(EntityPose.CROUCHING);
        companion.getNavigation().stop();
        companion.setVelocity(0.0D, companion.getVelocity().y, 0.0D);
        this.lastStatusCode = "task:sit:phase=resting";
        companion.getBehaviorSettings().setLastWorkCycleSummary(this.lastStatusCode);
        companion.getBehaviorSettings().setLastDialogueContextSummary(this.lastStatusCode);
    }

    private void stand(CompanionEntity companion) {
        this.autoSitting = false;
        this.seatTarget = null;
        this.sitUntilTick = -1L;
        this.standUpAtTick = -1L;
        companion.getSitController().stand();
        companion.setPose(EntityPose.STANDING);
        this.lastStatusCode = "task:sit:phase=stand";
        companion.getBehaviorSettings().setLastWorkCycleSummary(this.lastStatusCode);
        companion.getBehaviorSettings().setLastDialogueContextSummary(this.lastStatusCode);
    }

    private void maintainSit(CompanionEntity companion) {
        companion.getNavigation().stop();
        companion.setVelocity(0.0D, companion.getVelocity().y, 0.0D);
        companion.setPose(EntityPose.CROUCHING);
        companion.getBehaviorSettings().setLastWorkCycleSummary("task:sit:phase=resting");
        companion.getBehaviorSettings().setLastDialogueContextSummary("task:sit:phase=resting");
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner != null) {
            companion.getLookControl().lookAt(owner, (float) 18.0D, (float) 18.0D);
        }
    }

    private boolean shouldStart(CompanionEntity companion, long currentTick) {
        EmotionState emotion = companion.getEmotionController().getCurrent();
        boolean restfulEmotion = emotion == EmotionState.TIRED || emotion == EmotionState.CALM;
        boolean nightOrFire = companion.getPerceptionSnapshot().isNight()
            || companion.getPerceptionSnapshot().nearbyInteractableBlocks().stream().anyMatch(code -> code.contains("campfire"));
        return companion.isIdle()
            && restfulEmotion
            && nightOrFire
            && companion.getBehaviorSettings().getLastDangerScore() < 0.25D
            && !companion.getSitController().isSitting()
            && currentTick - companion.getBehaviorSettings().getLastPlayerCommandTick() > 60L;
    }

    private boolean shouldStand(CompanionEntity companion, long currentTick) {
        return companion.getPerceptionSnapshot().nearbyHostileCount() > 0
            || companion.getBehaviorSettings().getLastDangerScore() >= 0.35D
            || companion.getPerceptionSnapshot().ownerDistance() > 8.0D
            || currentTick >= this.sitUntilTick;
    }

    private static boolean canStandAt(World world, BlockPos pos) {
        return !world.getBlockState(pos).blocksMovement()
            && !world.getBlockState(pos.up()).blocksMovement()
            && world.getBlockState(pos.down()).blocksMovement();
    }

    private static BlockPos[] standingSpots(BlockPos source) {
        return new BlockPos[] {
            source.up(),
            source.north(),
            source.south(),
            source.east(),
            source.west()
        };
    }
}
