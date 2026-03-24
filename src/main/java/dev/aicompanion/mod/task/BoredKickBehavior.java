package dev.aicompanion.mod.task;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public final class BoredKickBehavior {
    static final int KICK_SEARCH_RANGE = 4;
    static final int KICK_ANIMATION_TICKS = 10;
    private static final long KICK_COOLDOWN_TICKS = 80L;
    private static final double KICK_SPEED = 0.75D;

    private long lastKickTick = -KICK_COOLDOWN_TICKS;
    private long animationUntilTick = -1L;
    private BlockPos kickTarget;
    private String lastStatusCode = "";

    public void tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        long currentTick = companion.getWorld().getTime();
        if (!shouldKick(companion)) {
            return;
        }
        if (this.animationUntilTick >= currentTick) {
            performKick(companion, this.kickTarget, true);
            return;
        }
        if (currentTick - this.lastKickTick < KICK_COOLDOWN_TICKS) {
            return;
        }
        BlockPos target = findKickTarget(companion);
        this.lastKickTick = currentTick;
        if (target != null) {
            this.kickTarget = target;
            performKick(companion, target, false);
            companion.getBehaviorSettings().setLastDialogueReply(ResponseTemplateLoader.get("bored_kick", "dialogue:idle:bored_kick"));
            return;
        }
        performFallbackShuffle(companion);
        companion.getBehaviorSettings().setLastDialogueReply(ResponseTemplateLoader.get("bored_idle", "dialogue:idle:bored_idle"));
    }

    public String lastStatusCode() {
        return this.lastStatusCode;
    }

    BlockPos findKickTarget(CompanionEntity companion) {
        BlockPos center = companion.getBlockPos();
        for (BlockPos candidate : BlockPos.iterateOutwards(center, KICK_SEARCH_RANGE, 1, KICK_SEARCH_RANGE)) {
            if (center.getSquaredDistance(candidate) > (double) (KICK_SEARCH_RANGE * KICK_SEARCH_RANGE)) {
                continue;
            }
            BlockState state = companion.getWorld().getBlockState(candidate);
            if (state.isOf(Blocks.GRAVEL) || state.isOf(Blocks.SAND) || state.isOf(Blocks.RED_SAND)) {
                return candidate.toImmutable();
            }
        }
        return null;
    }

    void performKick(CompanionEntity companion, BlockPos target, boolean animating) {
        if (target == null) {
            return;
        }
        double distance = Math.sqrt(companion.getBlockPos().getSquaredDistance(target));
        String phase = distance <= 1.5D || animating ? "kick" : "approach";
        this.lastStatusCode = "task:bored_kick:phase=" + phase + ":target="
            + target.getX() + "," + target.getY() + "," + target.getZ();
        companion.getBehaviorSettings().setLastWorkCycleSummary(this.lastStatusCode);
        companion.getBehaviorSettings().setLastDialogueContextSummary(this.lastStatusCode);
        companion.getLookControl().lookAt(target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D);
        if (distance > 1.5D && !animating) {
            companion.getNavigation().startMovingTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D, KICK_SPEED);
            return;
        }
        companion.getNavigation().stop();
        if (!animating) {
            this.animationUntilTick = companion.getWorld().getTime() + KICK_ANIMATION_TICKS;
            companion.swingHand(Hand.MAIN_HAND);
            return;
        }
        if (Math.floorMod((int) companion.getWorld().getTime(), 4) == 0) {
            companion.swingHand(Hand.MAIN_HAND);
        }
    }

    private void performFallbackShuffle(CompanionEntity companion) {
        int offset = Math.floorMod((int) companion.getWorld().getTime(), 2) == 0 ? 1 : -1;
        BlockPos candidate = companion.getBlockPos().add(offset, 0, 0);
        this.lastStatusCode = "task:bored_kick:phase=shuffle:target="
            + candidate.getX() + "," + candidate.getY() + "," + candidate.getZ();
        companion.getBehaviorSettings().setLastWorkCycleSummary(this.lastStatusCode);
        companion.getBehaviorSettings().setLastDialogueContextSummary(this.lastStatusCode);
        companion.getNavigation().startMovingTo(candidate.getX() + 0.5D, candidate.getY(), candidate.getZ() + 0.5D, KICK_SPEED);
    }

    private boolean shouldKick(CompanionEntity companion) {
        return companion.isIdle()
            && companion.getEmotionController().getCurrent() == EmotionState.BORED
            && companion.getBehaviorSettings().getLastDangerScore() < 0.35D
            && !companion.getSitController().isSitting();
    }
}
