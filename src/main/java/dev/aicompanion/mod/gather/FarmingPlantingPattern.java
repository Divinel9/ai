package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.BlockPos;

final class FarmingPlantingPattern {
    static final int PATTERN_MIN_DIMENSION = 3;

    record PlantingInstruction(BlockPos pos, String cropType) {}

    List<PlantingInstruction> getPattern(String cropType, FarmingTaskController.FieldBounds field) {
        if (field == null || field.area() <= 0) {
            return List.of();
        }
        List<PlantingInstruction> pattern = new ArrayList<>();
        boolean alternate = "carrot".equals(cropType) || "potato".equals(cropType);
        for (BlockPos pos : BlockPos.iterate(field.min(), field.max())) {
            if (alternate && Math.floorMod(pos.getX() + pos.getZ(), 2) != 0) {
                continue;
            }
            pattern.add(new PlantingInstruction(pos.toImmutable(), cropType));
        }
        return List.copyOf(pattern);
    }

    String emitCode(String cropType, int instructionCount) {
        return "farm:pattern:crop=" + normalize(cropType) + ":instructions=" + Math.max(0, instructionCount);
    }

    List<List<String>> optimizePlantingPattern(int width, int height, List<String> cropTypes) {
        int normalizedWidth = Math.max(PATTERN_MIN_DIMENSION, width);
        int normalizedHeight = Math.max(PATTERN_MIN_DIMENSION, height);
        List<String> normalizedCropTypes = cropTypes == null || cropTypes.isEmpty()
            ? List.of("wheat")
            : cropTypes.stream().map(this::normalize).toList();
        List<List<String>> pattern = new ArrayList<>();
        for (int z = 0; z < normalizedHeight; z++) {
            List<String> row = new ArrayList<>();
            for (int x = 0; x < normalizedWidth; x++) {
                row.add(normalizedCropTypes.get(Math.floorMod(x + z, normalizedCropTypes.size())));
            }
            pattern.add(List.copyOf(row));
        }
        return List.copyOf(pattern);
    }

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(java.util.Locale.ROOT);
    }
}
