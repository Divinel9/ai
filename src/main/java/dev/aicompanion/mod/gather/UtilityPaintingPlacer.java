package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class UtilityPaintingPlacer {
    static final int PAINTING_MAX_SIZE = 4;

    String selectPainting(int wallWidth, int wallHeight) {
        int size = Math.min(PAINTING_MAX_SIZE, Math.min(Math.max(1, wallWidth), Math.max(1, wallHeight)));
        return "painting_" + size + "x" + size;
    }

    String planPlacement(BlockPos wallPos, String paintingType) {
        BlockPos pos = wallPos == null ? BlockPos.ORIGIN : wallPos;
        return "utility:painting:type="
            + (paintingType == null || paintingType.isBlank() ? "painting_1x1" : paintingType.toLowerCase(java.util.Locale.ROOT))
            + ":pos="
            + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    String emitCode(BlockPos wallPos, int wallWidth, int wallHeight) {
        return planPlacement(wallPos, selectPainting(wallWidth, wallHeight));
    }
}
