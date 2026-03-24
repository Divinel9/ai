package dev.aicompanion.mod.dialogue.context;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class MetaphorResolver {
    private static final Map<String, String> METAPHOR_MAP = createMetaphorMap();

    public Optional<String> resolve(String expression) {
        if (expression == null || expression.isBlank()) {
            return Optional.empty();
        }
        String normalized = expression.trim().toLowerCase(Locale.ROOT);
        return METAPHOR_MAP.entrySet().stream()
            .filter(entry -> normalized.contains(entry.getKey()))
            .map(Map.Entry::getValue)
            .findFirst();
    }

    public boolean isMetaphor(String expression) {
        return resolve(expression).isPresent();
    }

    private static Map<String, String> createMetaphorMap() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("불 좀 꺼줘", "utility:extinguish");
        map.put("분위기 좀 밝혀", "build:light_area");
        map.put("길 좀 터줘", "build:clear_path");
        return Map.copyOf(map);
    }
}
