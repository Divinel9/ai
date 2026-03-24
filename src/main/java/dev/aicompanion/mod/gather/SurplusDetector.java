package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Map;

final class SurplusDetector {
    static final float SURPLUS_THRESHOLD_MULTIPLIER = 2.0F;
    private static final int DEFAULT_BASELINE = 16;

    Map<String, Integer> detectSurplus(Map<String, Integer> inventory, Map<String, Integer> reservedAmounts) {
        if (inventory == null || inventory.isEmpty()) {
            return Map.of();
        }
        Map<String, Integer> surplus = new LinkedHashMap<>();
        inventory.forEach((itemId, count) -> {
            int reserved = reservedAmounts == null ? 0 : reservedAmounts.getOrDefault(itemId, 0);
            int baseline = Math.max(DEFAULT_BASELINE, reserved);
            int threshold = Math.max(1, Math.round(baseline * SURPLUS_THRESHOLD_MULTIPLIER));
            if (count > threshold) {
                surplus.put(itemId, count - threshold);
            }
        });
        return Map.copyOf(surplus);
    }
}
