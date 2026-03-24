package dev.aicompanion.mod.task;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class FearHideBehavior {
    static final int FEAR_HIDE_MOB_THRESHOLD = 3;
    static final double HIDE_DISTANCE = 2.0D;
    private static final double HIDE_SPEED = 1.05D;
    private static final double DANGER_CLEAR_THRESHOLD = 0.4D;

    private boolean active;
    private BlockPos hideTarget;
    private String lastStatusCode = "";

    public void tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        if (this.active && shouldRelease(companion)) {
            clear(companion, "task:fear_hide:released");
            return;
        }
        if (!shouldHide(companion)) {
            return;
        }
        Optional<BlockPos> calculated = calculateHidePosition(companion);
        if (calculated.isEmpty()) {
            return;
        }
        this.active = true;
        this.hideTarget = calculated.get();
        executeHide(companion, this.hideTarget);
    }

    public String lastStatusCode() {
        return this.lastStatusCode;
    }

    Optional<BlockPos> calculateHidePosition(CompanionEntity companion) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) {
            return findCoverAround(companion.getWorld(), companion.getBlockPos(), companion.getBlockPos());
        }
        BlockPos ownerPos = owner.getBlockPos();
        int offsetX = -owner.getHorizontalFacing().getOffsetX();
        int offsetZ = -owner.getHorizontalFacing().getOffsetZ();
        BlockPos preferred = ownerPos.add((int) Math.round(offsetX * HIDE_DISTANCE), 0, (int) Math.round(offsetZ * HIDE_DISTANCE));
        return findCoverAround(companion.getWorld(), ownerPos, preferred);
    }

    void executeHide(CompanionEntity companion, BlockPos target) {
        if (target == null) {
            return;
        }
        double distance = Math.sqrt(companion.getBlockPos().getSquaredDistance(target));
        String phase = distance <= 1.5D ? "hold" : "move";
        this.lastStatusCode = "task:fear_hide:phase=" + phase + ":hostiles=" + companion.getPerceptionSnapshot().nearbyHostileCount();
        companion.getBehaviorSettings().setLastWorkCycleSummary(this.lastStatusCode);
        companion.getBehaviorSettings().setLastDialogueContextSummary(this.lastStatusCode);
        if (distance <= 1.5D) {
            companion.getNavigation().stop();
            ServerPlayerEntity owner = companion.getOwnerPlayer();
            if (owner != null) {
                companion.getLookControl().lookAt(owner, (float) 20.0D, (float) 20.0D);
            }
            return;
        }
        companion.getNavigation().startMovingTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D, HIDE_SPEED);
        companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.FOLLOW_PLAYER);
    }

    private boolean shouldHide(CompanionEntity companion) {
        return companion.getPerceptionSnapshot().nearbyHostileCount() >= FEAR_HIDE_MOB_THRESHOLD
            && (companion.getEmotionController().getCurrent() == EmotionState.AFRAID
                || companion.getBehaviorSettings().getLastDangerScore() >= 0.75D)
            && !companion.getSitController().isSitting();
    }

    private boolean shouldRelease(CompanionEntity companion) {
        return companion.getPerceptionSnapshot().nearbyHostileCount() < FEAR_HIDE_MOB_THRESHOLD
            || (companion.getEmotionController().getCurrent() != EmotionState.AFRAID
                && companion.getBehaviorSettings().getLastDangerScore() <= DANGER_CLEAR_THRESHOLD);
    }

    private void clear(CompanionEntity companion, String statusCode) {
        this.active = false;
        this.hideTarget = null;
        this.lastStatusCode = statusCode;
        companion.getBehaviorSettings().setLastWorkCycleSummary(statusCode);
        companion.getBehaviorSettings().setLastDialogueContextSummary(statusCode);
    }

    private Optional<BlockPos> findCoverAround(World world, BlockPos anchor, BlockPos preferred) {
        BlockPos safePreferred = preferred == null ? anchor : preferred;
        for (int radius = 0; radius <= 3; radius++) {
            for (BlockPos candidate : BlockPos.iterateOutwards(safePreferred, radius, 1, radius)) {
                if (!hasHeadroom(world, candidate) || !hasSupport(world, candidate)) {
                    continue;
                }
                if (solidNeighborCount(world, candidate) <= 0) {
                    continue;
                }
                if (anchor.getSquaredDistance(candidate) > 36.0D) {
                    continue;
                }
                return Optional.of(candidate.toImmutable());
            }
        }
        return Optional.empty();
    }

    private static boolean hasHeadroom(World world, BlockPos pos) {
        return !world.getBlockState(pos).blocksMovement() && !world.getBlockState(pos.up()).blocksMovement();
    }

    private static boolean hasSupport(World world, BlockPos pos) {
        return world.getBlockState(pos.down()).blocksMovement();
    }

    private static int solidNeighborCount(World world, BlockPos pos) {
        int count = 0;
        for (BlockPos candidate : new BlockPos[] {pos.north(), pos.south(), pos.east(), pos.west()}) {
            BlockState state = world.getBlockState(candidate);
            if (state.blocksMovement()) {
                count++;
            }
        }
        return count;
    }
}
