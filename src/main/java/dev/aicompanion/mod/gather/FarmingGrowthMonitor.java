package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class FarmingGrowthMonitor {
    static final int MONITOR_INTERVAL_TICKS = 100;
    static final int WHEAT_MAX_AGE = 7;
    static final int CARROT_MAX_AGE = 7;
    static final int POTATO_MAX_AGE = 7;

    int getGrowthStage(BlockPos cropPos, ServerWorld world) {
        if (cropPos == null || world == null) {
            return 0;
        }
        BlockState state = world.getBlockState(cropPos);
        if (!(state.getBlock() instanceof CropBlock crop)) {
            return 0;
        }
        return crop.getAge(state);
    }

    int getMaxStage(BlockPos cropPos, ServerWorld world) {
        if (cropPos == null || world == null) {
            return 0;
        }
        BlockState state = world.getBlockState(cropPos);
        if (!(state.getBlock() instanceof CropBlock crop)) {
            return 0;
        }
        return crop.getMaxAge();
    }

    Map<BlockPos, Integer> monitorGrowthStages(BlockPos fieldMin, BlockPos fieldMax, ServerWorld world) {
        if (fieldMin == null || fieldMax == null || world == null) {
            return Map.of();
        }
        Map<BlockPos, Integer> stages = new LinkedHashMap<>();
        for (BlockPos pos : BlockPos.iterate(fieldMin, fieldMax)) {
            BlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof CropBlock crop) {
                stages.put(pos.toImmutable(), crop.getAge(state));
            }
        }
        return Map.copyOf(stages);
    }

    Map<BlockPos, Integer> monitorGrowthStages(Map<BlockPos, Integer> stageSnapshot) {
        if (stageSnapshot == null || stageSnapshot.isEmpty()) {
            return Map.of();
        }
        return stageSnapshot.entrySet().stream()
            .collect(java.util.stream.Collectors.toUnmodifiableMap(entry -> entry.getKey().toImmutable(), Map.Entry::getValue));
    }

    int countMatureCrops(Map<BlockPos, Integer> ages, Map<BlockPos, Integer> maxAges) {
        if (ages == null || ages.isEmpty()) {
            return 0;
        }
        int mature = 0;
        for (Map.Entry<BlockPos, Integer> entry : ages.entrySet()) {
            if (entry.getValue() >= Math.max(1, maxAges == null ? 0 : maxAges.getOrDefault(entry.getKey(), 0))) {
                mature++;
            }
        }
        return mature;
    }

    double averageGrowth(Map<BlockPos, Integer> ages, Map<BlockPos, Integer> maxAges) {
        if (ages == null || ages.isEmpty()) {
            return 0.0D;
        }
        double total = 0.0D;
        int count = 0;
        for (Map.Entry<BlockPos, Integer> entry : ages.entrySet()) {
            int max = Math.max(1, maxAges == null ? 0 : maxAges.getOrDefault(entry.getKey(), 0));
            total += Math.max(0, entry.getValue()) / (double) max;
            count++;
        }
        return count == 0 ? 0.0D : total / count;
    }

    String emitCode(BlockPos cropPos, int stage, int maxStage) {
        String position = cropPos == null ? "0,0,0" : cropPos.getX() + "," + cropPos.getY() + "," + cropPos.getZ();
        return "farm:growth:pos=" + position + ":stage=" + Math.max(0, stage) + "/" + Math.max(0, maxStage);
    }
}
