package dev.aicompanion.mod.gather.safety;

import java.util.function.ToIntFunction;
import net.minecraft.util.math.BlockPos;

public final class CliffSafetyChecker {
    public static final int CLIFF_HEIGHT = 3;

    private CliffSafetyChecker() {
    }

    public static CliffAssessment checkCliff(BlockPos itemPos, ToIntFunction<BlockPos> floorYLookup) {
        if (itemPos == null || floorYLookup == null) {
            return CliffAssessment.safe();
        }
        int floorY = floorYLookup.applyAsInt(itemPos);
        int dropHeight = Math.max(0, itemPos.getY() - floorY);
        if (dropHeight >= CLIFF_HEIGHT) {
            return new CliffAssessment(true, dropHeight, 3.0D, "gather:safety:cliff_caution:drop=" + dropHeight);
        }
        return CliffAssessment.safe();
    }

    public record CliffAssessment(boolean caution, int dropHeight, double scorePenalty, String statusCode) {
        public static CliffAssessment safe() {
            return new CliffAssessment(false, 0, 0.0D, "");
        }
    }
}
