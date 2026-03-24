package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.BlockPos;

final class FarmingFieldPartitioner {
    static final int MIN_PARTITION_SIZE = 9;

    record FieldPartition(String cropType, BlockPos min, BlockPos max, int area) {}

    List<FieldPartition> partitionField(BlockPos min, BlockPos max, List<String> cropTypes) {
        if (min == null || max == null || cropTypes == null || cropTypes.isEmpty()) {
            return List.of();
        }
        int width = Math.max(1, max.getX() - min.getX() + 1);
        int depth = Math.max(1, max.getZ() - min.getZ() + 1);
        int totalArea = width * depth;
        int baseArea = Math.max(MIN_PARTITION_SIZE, totalArea / cropTypes.size());
        List<FieldPartition> partitions = new ArrayList<>();
        int currentMinX = min.getX();
        for (int index = 0; index < cropTypes.size(); index++) {
            int remaining = cropTypes.size() - index;
            int nextWidth = Math.max(1, (width - (currentMinX - min.getX())) / remaining);
            int partitionMaxX = index == cropTypes.size() - 1 ? max.getX() : Math.min(max.getX(), currentMinX + nextWidth - 1);
            BlockPos partitionMin = new BlockPos(currentMinX, min.getY(), min.getZ());
            BlockPos partitionMax = new BlockPos(partitionMaxX, max.getY(), max.getZ());
            int area = Math.max(baseArea, (partitionMaxX - currentMinX + 1) * depth);
            partitions.add(new FieldPartition(cropTypes.get(index), partitionMin, partitionMax, area));
            currentMinX = partitionMaxX + 1;
        }
        return List.copyOf(partitions);
    }
}
