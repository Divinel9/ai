package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.List;
import net.minecraft.util.math.BlockPos;

final class FarmingFieldCreator {
    static final int DEFAULT_FIELD_WIDTH = 9;
    static final int DEFAULT_FIELD_DEPTH = 9;
    static final int DEFAULT_FIELD_SIZE = 9;
    static final int WATER_SPACING = 4;
    static final double TILL_RANGE = 4.0D;
    static final int MIN_FLAT_AREA = 81;

    record FieldPlan(int width, int depth, String cropType, List<BlockPos> waterPositions, int soilBlocks) {}

    FieldPlan planField(int width, int depth, String cropType) {
        int normalizedWidth = Math.max(1, width);
        int normalizedDepth = Math.max(1, depth);
        List<BlockPos> waterPositions = getWaterPositions(normalizedWidth, normalizedDepth);
        return new FieldPlan(
            normalizedWidth,
            normalizedDepth,
            normalize(cropType),
            waterPositions,
            getSoilBlocks(normalizedWidth, normalizedDepth, waterPositions.size())
        );
    }

    List<BlockPos> getWaterPositions(int width, int depth) {
        java.util.List<BlockPos> positions = new java.util.ArrayList<>();
        for (int x = WATER_SPACING; x < Math.max(1, width); x += WATER_SPACING * 2) {
            for (int z = WATER_SPACING; z < Math.max(1, depth); z += WATER_SPACING * 2) {
                positions.add(new BlockPos(x, 0, z));
            }
        }
        if (positions.isEmpty()) {
            positions.add(new BlockPos(Math.max(0, width / 2), 0, Math.max(0, depth / 2)));
        }
        return positions;
    }

    int getSoilBlocks(int width, int depth, int waterSources) {
        int totalBlocks = Math.max(1, width) * Math.max(1, depth);
        return Math.max(0, totalBlocks - Math.max(0, waterSources));
    }

    FieldPlan planDefaultField(String cropType) {
        return planField(DEFAULT_FIELD_SIZE, DEFAULT_FIELD_SIZE, cropType);
    }

    boolean isFlatEnough(java.util.List<Integer> heights) {
        if (heights == null || heights.size() < MIN_FLAT_AREA) {
            return false;
        }
        int min = heights.stream().mapToInt(Integer::intValue).min().orElse(0);
        int max = heights.stream().mapToInt(Integer::intValue).max().orElse(0);
        return max - min <= 1;
    }

    String emitCode(int width, int depth, String cropType) {
        return "farm:field_created:size=" + Math.max(1, width) + "x" + Math.max(1, depth) + ":crop=" + normalize(cropType);
    }

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(Locale.ROOT);
    }
}
