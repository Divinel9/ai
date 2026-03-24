package dev.aicompanion.mod.gather;

import java.util.List;
import net.minecraft.util.math.BlockPos;

final class FarmingNearestFieldFinder {
    static final int NEAREST_FIELD_MAX_SEARCH = 10;

    BlockPos findNearestField(BlockPos currentPos, List<BlockPos> fieldCenters) {
        if (currentPos == null || fieldCenters == null || fieldCenters.isEmpty()) {
            return null;
        }
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos candidate : fieldCenters) {
            if (candidate == null) {
                continue;
            }
            double distance = candidate.getSquaredDistance(currentPos);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }
        return best == null ? null : best.toImmutable();
    }

    String emitCode(BlockPos fieldCenter) {
        String coords = fieldCenter == null ? "0,0,0" : fieldCenter.getX() + "," + fieldCenter.getY() + "," + fieldCenter.getZ();
        return "farm:nearest_field:center=" + coords;
    }
}
