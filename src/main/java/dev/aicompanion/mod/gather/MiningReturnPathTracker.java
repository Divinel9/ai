package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

public final class MiningReturnPathTracker {
    public ReturnPlan plan(BlockPos currentPos, BlockPos anchorPos, boolean inventoryPressured, boolean dangerHigh) {
        if (currentPos == null || anchorPos == null) {
            return new ReturnPlan(null, 0, false, "gather:mining:return:anchor=-:steps=0:urgent=false");
        }
        int steps = Math.abs(currentPos.getX() - anchorPos.getX())
            + Math.abs(currentPos.getY() - anchorPos.getY())
            + Math.abs(currentPos.getZ() - anchorPos.getZ());
        boolean urgent = inventoryPressured || dangerHigh || steps >= 48;
        String statusCode = "gather:mining:return:anchor=" + formatPos(anchorPos)
            + ":steps=" + steps
            + ":urgent=" + urgent;
        return new ReturnPlan(anchorPos.toImmutable(), steps, urgent, statusCode);
    }

    private static String formatPos(BlockPos pos) {
        if (pos == null) {
            return "-";
        }
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    public record ReturnPlan(BlockPos anchor, int steps, boolean urgent, String statusCode) {
        public ReturnPlan {
            steps = Math.max(0, steps);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:return:anchor=-:steps=0:urgent=false"
                : statusCode;
        }
    }
}
