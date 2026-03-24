package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.BlockPos;

final class AutoFieldExpander {
    static final int WATER_RANGE = 4;
    static final int MAX_FIELD_SIZE = 15;

    List<BlockPos> planExpansion(BlockPos center, int currentSize, int targetSize) {
        if (center == null) {
            return List.of();
        }
        int normalizedCurrent = normalizeSize(currentSize);
        int normalizedTarget = Math.max(normalizedCurrent, normalizeSize(targetSize));
        int currentRadius = normalizedCurrent / 2;
        int targetRadius = normalizedTarget / 2;
        List<BlockPos> expansion = new ArrayList<>();
        for (int x = -targetRadius; x <= targetRadius; x++) {
            for (int z = -targetRadius; z <= targetRadius; z++) {
                if (Math.abs(x) <= currentRadius && Math.abs(z) <= currentRadius) {
                    continue;
                }
                expansion.add(center.add(x, 0, z).toImmutable());
            }
        }
        return expansion;
    }

    boolean needsWater(BlockPos pos, List<BlockPos> waterSources) {
        if (pos == null || waterSources == null || waterSources.isEmpty()) {
            return true;
        }
        return waterSources.stream().noneMatch(source ->
            Math.abs(source.getX() - pos.getX()) <= WATER_RANGE
                && Math.abs(source.getZ() - pos.getZ()) <= WATER_RANGE
        );
    }

    private int normalizeSize(int requestedSize) {
        int clamped = Math.max(1, Math.min(MAX_FIELD_SIZE, requestedSize));
        return clamped % 2 == 0 ? clamped - 1 : clamped;
    }
}
