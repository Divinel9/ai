package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class AnimalEscapeDetector {
    static final int ESCAPE_MARGIN_BLOCKS = 2;

    int detectEscapedCount(List<BlockPos> positions, BlockPos penCenter, int allowedDistance) {
        if (positions == null || positions.isEmpty() || penCenter == null) {
            return 0;
        }
        int distance = Math.max(1, allowedDistance);
        int escaped = 0;
        for (BlockPos pos : positions) {
            if (pos == null) {
                continue;
            }
            if (pos.getManhattanDistance(penCenter) > distance) {
                escaped++;
            }
        }
        return escaped;
    }

    boolean detectEscape(String animalId, BlockPos penMin, BlockPos penMax, BlockPos currentPos) {
        if (penMin == null || penMax == null || currentPos == null) {
            return false;
        }
        int minX = Math.min(penMin.getX(), penMax.getX()) - ESCAPE_MARGIN_BLOCKS;
        int maxX = Math.max(penMin.getX(), penMax.getX()) + ESCAPE_MARGIN_BLOCKS;
        int minY = Math.min(penMin.getY(), penMax.getY()) - ESCAPE_MARGIN_BLOCKS;
        int maxY = Math.max(penMin.getY(), penMax.getY()) + ESCAPE_MARGIN_BLOCKS;
        int minZ = Math.min(penMin.getZ(), penMax.getZ()) - ESCAPE_MARGIN_BLOCKS;
        int maxZ = Math.max(penMin.getZ(), penMax.getZ()) + ESCAPE_MARGIN_BLOCKS;
        return currentPos.getX() < minX || currentPos.getX() > maxX
            || currentPos.getY() < minY || currentPos.getY() > maxY
            || currentPos.getZ() < minZ || currentPos.getZ() > maxZ;
    }

    String emitCode(String animalType, int count, String penId) {
        return "animal:escaped:type=" + normalize(animalType) + ":count=" + Math.max(0, count) + ":pen=" + normalize(penId);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }
}
