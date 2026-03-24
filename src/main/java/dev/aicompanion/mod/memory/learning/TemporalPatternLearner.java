package dev.aicompanion.mod.memory.learning;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class TemporalPatternLearner {
    public static final int TIME_SLOTS = 4;
    private static final long SLOT_TICKS = 4000L;
    private static final long DAY_TICKS = 24000L;

    private TemporalPatternLearner() {
    }

    public static Map<Integer, Integer> learnTimePattern(List<MemoryEvent> events, String eventType) {
        Map<Integer, Integer> counts = new LinkedHashMap<>();
        for (int slot = 0; slot < TIME_SLOTS; slot++) {
            counts.put(slot, 0);
        }
        if (events == null || events.isEmpty() || eventType == null || eventType.isBlank()) {
            return counts;
        }
        MemoryEventType type = resolve(eventType);
        if (type == null) {
            return counts;
        }
        for (MemoryEvent event : events) {
            if (event == null || event.type() != type) {
                continue;
            }
            int slot = (int) (Math.floorMod(event.gameTime(), DAY_TICKS) / SLOT_TICKS);
            counts.computeIfPresent(Math.max(0, Math.min(TIME_SLOTS - 1, slot)), (ignored, value) -> value + 1);
        }
        return counts;
    }

    private static MemoryEventType resolve(String eventType) {
        try {
            return MemoryEventType.valueOf(Objects.requireNonNull(eventType).trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
