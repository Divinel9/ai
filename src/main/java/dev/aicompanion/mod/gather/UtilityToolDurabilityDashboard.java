package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.Map;

final class UtilityToolDurabilityDashboard {
    static final int DURABILITY_WARNING_PERCENT = 20;

    String generateDashboard(Map<String, Integer> toolDurabilities) {
        Map<String, Integer> safeDurability = toolDurabilities == null ? Map.of() : toolDurabilities;
        String lowest = safeDurability.entrySet().stream()
            .min(Comparator.comparingInt(Map.Entry::getValue))
            .map(Map.Entry::getKey)
            .orElse("none");
        int percent = safeDurability.getOrDefault(lowest, 100);
        return "utility:durability_dashboard:tools=" + safeDurability.size() + ":lowest=" + lowest + ":percent=" + percent;
    }
}
