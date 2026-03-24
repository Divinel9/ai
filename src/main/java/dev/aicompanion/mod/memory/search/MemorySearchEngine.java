package dev.aicompanion.mod.memory.search;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemorySystem;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class MemorySearchEngine {
    public static final int DEFAULT_SEARCH_LIMIT = 20;

    private MemorySearchEngine() {
    }

    public static List<MemoryEvent> search(MemorySystem memorySystem, String keyword, int limit) {
        if (memorySystem == null || keyword == null || keyword.isBlank()) {
            return List.of();
        }
        String normalized = keyword.toLowerCase(Locale.ROOT);
        int safeLimit = limit <= 0 ? DEFAULT_SEARCH_LIMIT : limit;
        return memorySystem.snapshot().stream()
            .filter(event -> event.summary() != null && event.summary().toLowerCase(Locale.ROOT).contains(normalized)
                || memorySystem.tagsFor(event).stream().anyMatch(tag -> tag.contains(normalized))
                || event.type().name().toLowerCase(Locale.ROOT).contains(normalized))
            .sorted(Comparator.comparingLong(MemoryEvent::gameTime).reversed())
            .limit(safeLimit)
            .toList();
    }
}
