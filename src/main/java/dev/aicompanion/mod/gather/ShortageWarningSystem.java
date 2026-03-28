package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class ShortageWarningSystem {
    static final int WARNING_FOOD_MIN = 5;
    static final float WARNING_TOOL_DURABILITY_PCT = 0.2F;
    static final String SHORTAGE_CODE = "resource.shortage";
    static final int SHORTAGE_PRIORITY_FOOD = 100;
    static final int SHORTAGE_PRIORITY_TOOL = 80;
    static final int SHORTAGE_PRIORITY_BLOCK = 40;

    Map<String, Integer> checkShortage(Map<String, Integer> inventory, Map<String, Integer> minRequired) {
        if (minRequired == null || minRequired.isEmpty()) {
            return Map.of();
        }
        Map<String, Integer> shortages = new LinkedHashMap<>();
        minRequired.forEach((itemId, required) -> {
            int available = inventory == null ? 0 : inventory.getOrDefault(itemId, 0);
            if (available < required) {
                shortages.put(normalize(itemId), required - available);
            }
        });
        if ((inventory == null ? 0 : inventory.getOrDefault("bread", 0) + inventory.getOrDefault("cooked_beef", 0)) < WARNING_FOOD_MIN) {
            shortages.putIfAbsent("food", WARNING_FOOD_MIN - (inventory == null ? 0 : inventory.getOrDefault("bread", 0) + inventory.getOrDefault("cooked_beef", 0)));
        }
        return Map.copyOf(shortages);
    }

    List<String> prioritizeShortages(List<String> shortageItems) {
        if (shortageItems == null || shortageItems.isEmpty()) {
            return List.of();
        }
        return shortageItems.stream()
            .map(ShortageWarningSystem::normalize)
            .sorted(Comparator
                .comparingInt((String item) -> -priority(item))
                .thenComparing(item -> item))
            .toList();
    }

    String emitCode(Map<String, Integer> shortages) {
        if (shortages == null || shortages.isEmpty()) {
            return "";
        }
        List<String> prioritized = prioritizeShortages(List.copyOf(shortages.keySet()));
        if (prioritized.isEmpty()) {
            return "";
        }
        String top = prioritized.getFirst();
        return SHORTAGE_CODE + ":item=" + top + ":missing=" + shortages.getOrDefault(top, 0);
    }

    private static int priority(String itemId) {
        if (itemId.equals("food") || itemId.contains("bread") || itemId.contains("cooked_")) {
            return SHORTAGE_PRIORITY_FOOD;
        }
        if (itemId.endsWith("pickaxe") || itemId.endsWith("axe") || itemId.endsWith("shovel")) {
            return SHORTAGE_PRIORITY_TOOL;
        }
        return SHORTAGE_PRIORITY_BLOCK;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
