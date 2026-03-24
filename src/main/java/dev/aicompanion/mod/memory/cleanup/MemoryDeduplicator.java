package dev.aicompanion.mod.memory.cleanup;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class MemoryDeduplicator {
    public static final int DEDUP_TIME_WINDOW = 10;
    public static final int DEDUP_DISTANCE = 1;

    private MemoryDeduplicator() {
    }

    public static int deduplicate(MemorySystem memorySystem, String type) {
        if (memorySystem == null || type == null || type.isBlank()) {
            return 0;
        }
        MemoryEventType resolved = MemoryEventType.valueOf(type.toUpperCase(Locale.ROOT));
        Set<String> seen = new HashSet<>();
        int duplicates = 0;
        for (MemoryEvent event : memorySystem.snapshot()) {
            if (event.type() != resolved || event.position() == null) {
                continue;
            }
            String key = event.type() + ":" + event.summary() + ":" + (event.position().getX() / Math.max(1, DEDUP_DISTANCE)) + ":" + (event.position().getZ() / Math.max(1, DEDUP_DISTANCE)) + ":" + (event.gameTime() / DEDUP_TIME_WINDOW);
            if (!seen.add(key)) {
                duplicates++;
            }
        }
        return duplicates;
    }

    public static List<MemoryEvent> deduplicate(List<MemoryEvent> events) {
        if (events == null || events.isEmpty()) {
            return List.of();
        }
        Set<String> seen = new HashSet<>();
        return events.stream()
            .filter(event -> {
                String key = event.type() + ":" + event.summary() + ":" + (event.position() == null ? 0L : event.position().asLong()) + ":" + (event.gameTime() / 100L);
                return seen.add(key);
            })
            .toList();
    }
}
