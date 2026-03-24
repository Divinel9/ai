package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class ContextProviderSupport {
    private ContextProviderSupport() {
    }

    static Map<String, String> map() {
        return new LinkedHashMap<>();
    }

    static void put(Map<String, String> map, String key, Object value) {
        if (map == null || key == null || key.isBlank() || value == null) {
            return;
        }
        String normalized = String.valueOf(value).trim();
        if (!normalized.isBlank()) {
            map.put(key, normalized);
        }
    }

    static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    static String join(List<String> values, int limit) {
        if (values == null || values.isEmpty() || limit <= 0) {
            return "";
        }
        return values.stream()
            .filter(value -> value != null && !value.isBlank())
            .limit(limit)
            .map(value -> value.replace(' ', '_'))
            .reduce((left, right) -> left + "," + right)
            .orElse("");
    }

    static long timeOfDay(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return 0L;
        }
        return Math.floorMod(companion.getWorld().getTimeOfDay(), 24000L);
    }

    static String timePhase(CompanionEntity companion) {
        long time = timeOfDay(companion);
        if (time < 1000L) {
            return "sunrise";
        }
        if (time < 12000L) {
            return "day";
        }
        if (time < 13000L) {
            return "sunset";
        }
        return "night";
    }
}
