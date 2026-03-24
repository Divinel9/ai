package dev.aicompanion.mod.memory.management;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import dev.aicompanion.mod.AiCompanionMod;

public final class TypeCapacityAllocator {
    private TypeCapacityAllocator() {
    }

    public static List<MemoryEvent> allocateCapacity(List<MemoryEvent> events, Map<String, Integer> typeQuotas) {
        if (events == null || events.isEmpty()) {
            return List.of();
        }
        Map<MemoryEventType, Integer> quotas = new EnumMap<>(MemoryEventType.class);
        for (MemoryEventType type : MemoryEventType.values()) {
            quotas.put(type, 100);
        }
        if (typeQuotas != null) {
            typeQuotas.forEach((key, value) -> {
                try {
                    quotas.put(MemoryEventType.valueOf(key.trim().toUpperCase(java.util.Locale.ROOT)), Math.max(0, value));
                } catch (IllegalArgumentException exception) {
                    AiCompanionMod.LOGGER.debug("Invalid MemoryEventType in type quotas: {}", key, exception);
                }
            });
        }
        Map<MemoryEventType, Integer> counts = new HashMap<>();
        List<MemoryEvent> retained = new ArrayList<>();
        for (MemoryEvent event : events.stream().sorted(java.util.Comparator.comparingLong(MemoryEvent::gameTime).reversed()).toList()) {
            MemoryEventType type = event.type();
            int used = counts.getOrDefault(type, 0);
            if (used >= quotas.getOrDefault(type, 100)) {
                continue;
            }
            retained.add(event);
            counts.put(type, used + 1);
        }
        return retained;
    }

    public static Map<String, Integer> allocate(int totalCapacity) {
        int safeCapacity = Math.max(1, totalCapacity);
        Map<String, Integer> allocations = new LinkedHashMap<>();
        allocations.put("combat", Math.max(1, (int) Math.round(safeCapacity * 0.2D)));
        allocations.put("build", Math.max(1, (int) Math.round(safeCapacity * 0.25D)));
        allocations.put("social", Math.max(1, (int) Math.round(safeCapacity * 0.2D)));
        allocations.put("explore", Math.max(1, (int) Math.round(safeCapacity * 0.15D)));
        int used = allocations.values().stream().mapToInt(Integer::intValue).sum();
        allocations.put("other", Math.max(1, safeCapacity - used));
        return Map.copyOf(allocations);
    }
}
