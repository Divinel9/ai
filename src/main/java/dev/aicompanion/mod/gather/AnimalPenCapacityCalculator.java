package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class AnimalPenCapacityCalculator {
    static final int BLOCKS_PER_ANIMAL = 4;

    record PenCapacity(int optimalCapacity, int maxCapacity) {}

    PenCapacity calculateCapacity(BlockPos penMin, BlockPos penMax) {
        if (penMin == null || penMax == null) {
            return new PenCapacity(0, 0);
        }
        int width = Math.abs(penMax.getX() - penMin.getX()) + 1;
        int depth = Math.abs(penMax.getZ() - penMin.getZ()) + 1;
        int area = width * depth;
        int optimal = area / BLOCKS_PER_ANIMAL;
        return new PenCapacity(optimal, Math.max(optimal, optimal + Math.max(1, optimal / 2)));
    }

    String emitCode(PenCapacity capacity) {
        PenCapacity normalized = capacity == null ? new PenCapacity(0, 0) : capacity;
        return "animal:pen_capacity:optimal=" + normalized.optimalCapacity() + ":max=" + normalized.maxCapacity();
    }
}
