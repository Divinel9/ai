package dev.aicompanion.mod.memory.graph;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class MemoryGraphBuilder {
    public static final int MAX_CHAIN_DEPTH = 5;

    private final Map<String, String> causeByEventId = new LinkedHashMap<>();

    public void linkCause(String eventId, String causeEventId) {
        if (eventId == null || eventId.isBlank() || causeEventId == null || causeEventId.isBlank() || eventId.equals(causeEventId)) {
            return;
        }
        this.causeByEventId.put(eventId, causeEventId);
    }

    public List<String> getCausalChain(String eventId) {
        if (eventId == null || eventId.isBlank()) {
            return List.of();
        }
        List<String> chain = new ArrayList<>();
        String cursor = eventId;
        int depth = 0;
        while (cursor != null && !cursor.isBlank() && depth < MAX_CHAIN_DEPTH) {
            chain.addFirst(cursor);
            cursor = this.causeByEventId.get(cursor);
            depth++;
        }
        return chain;
    }
}
