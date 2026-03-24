package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class UtilityCopperAgingTracker {
    static final int COPPER_AGING_STAGES = 4;

    String trackAgingStage(BlockPos copperPos, long placedTick, long currentTick) {
        BlockPos pos = copperPos == null ? BlockPos.ORIGIN : copperPos;
        long elapsed = Math.max(0L, currentTick - placedTick);
        int stage = (int) Math.min(COPPER_AGING_STAGES - 1, elapsed / 24000L);
        return "utility:copper:stage=" + stage + ":pos=" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }
}
