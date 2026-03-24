package dev.aicompanion.mod.memory.query;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.index.SpatialMemoryIndex;
import java.util.List;
import net.minecraft.util.math.BlockPos;

public final class NearbyEventFinder {
    public NearbyEventFinder() {}

    public static List<MemoryEvent> findNearby(SpatialMemoryIndex index, BlockPos center, int radius, String type) {
        if (index == null) {
            return List.of();
        }
        return index.queryByArea(center, radius).stream()
            .filter(event -> type == null || type.isBlank() || event.type().name().equalsIgnoreCase(type))
            .toList();
    }

    public List<MemoryEvent> findNearby(BlockPos center, int radius, List<MemoryEvent> events) {
        if (center == null || radius < 0 || events == null || events.isEmpty()) {
            return List.of();
        }
        return events.stream()
            .filter(event -> event.position() != null && event.position().isWithinDistance(center, radius))
            .toList();
    }

    public List<MemoryEvent> findRecent(long currentTick, long maxAge, List<MemoryEvent> events) {
        if (events == null || events.isEmpty() || maxAge < 0L) {
            return List.of();
        }
        return events.stream()
            .filter(event -> currentTick - event.gameTime() <= maxAge)
            .toList();
    }

    public List<MemoryEvent> findByType(MemoryEventType type, List<MemoryEvent> events) {
        if (type == null || events == null || events.isEmpty()) {
            return List.of();
        }
        return events.stream()
            .filter(event -> event.type() == type)
            .toList();
    }
}
