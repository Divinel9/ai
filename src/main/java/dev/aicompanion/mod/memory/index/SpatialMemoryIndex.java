package dev.aicompanion.mod.memory.index;

import dev.aicompanion.mod.memory.MemoryEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

public final class SpatialMemoryIndex {
    public static final int INDEX_GRID_SIZE = 16;
    private final Map<Long, List<MemoryEvent>> buckets = new HashMap<>();

    public void clear() {
        this.buckets.clear();
    }

    public void indexByPosition(MemoryEvent event) {
        if (event == null || event.position() == null) {
            return;
        }
        this.buckets.computeIfAbsent(key(event.position()), ignored -> new ArrayList<>()).add(event);
    }

    public List<MemoryEvent> queryByArea(BlockPos center, int radius) {
        if (center == null || radius < 0) {
            return List.of();
        }
        List<MemoryEvent> matches = new ArrayList<>();
        int gridRadius = Math.max(1, (int) Math.ceil(radius / (double) INDEX_GRID_SIZE));
        int centerX = Math.floorDiv(center.getX(), INDEX_GRID_SIZE);
        int centerZ = Math.floorDiv(center.getZ(), INDEX_GRID_SIZE);
        for (int x = centerX - gridRadius; x <= centerX + gridRadius; x++) {
            for (int z = centerZ - gridRadius; z <= centerZ + gridRadius; z++) {
                for (MemoryEvent event : this.buckets.getOrDefault((((long) x) << 32) ^ (z & 0xffffffffL), List.of())) {
                    if (event.position() != null && event.position().isWithinDistance(center, radius)) {
                        matches.add(event);
                    }
                }
            }
        }
        return matches;
    }

    private static long key(BlockPos pos) {
        long x = Math.floorDiv(pos.getX(), INDEX_GRID_SIZE);
        long z = Math.floorDiv(pos.getZ(), INDEX_GRID_SIZE);
        return (x << 32) ^ (z & 0xffffffffL);
    }
}
