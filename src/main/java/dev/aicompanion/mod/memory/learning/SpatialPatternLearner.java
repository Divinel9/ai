package dev.aicompanion.mod.memory.learning;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

public final class SpatialPatternLearner {
    public static final int CLUSTER_RADIUS = 32;

    private SpatialPatternLearner() {
    }

    public static Map<Long, Integer> learnSpatialPattern(List<MemoryEvent> events, String eventType) {
        Map<Long, Integer> clusters = new LinkedHashMap<>();
        if (events == null || events.isEmpty() || eventType == null || eventType.isBlank()) {
            return clusters;
        }
        MemoryEventType type = resolve(eventType);
        if (type == null) {
            return clusters;
        }
        for (MemoryEvent event : events) {
            if (event == null || event.type() != type || event.position() == null) {
                continue;
            }
            clusters.merge(clusterKey(event.position()), 1, Integer::sum);
        }
        return clusters;
    }

    private static long clusterKey(BlockPos pos) {
        long x = Math.floorDiv(pos.getX(), CLUSTER_RADIUS);
        long z = Math.floorDiv(pos.getZ(), CLUSTER_RADIUS);
        return (x << 32) ^ (z & 0xffffffffL);
    }

    private static MemoryEventType resolve(String eventType) {
        try {
            return MemoryEventType.valueOf(eventType.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
