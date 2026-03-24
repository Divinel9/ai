package dev.aicompanion.mod.memory.report;

import dev.aicompanion.mod.memory.MemorySystem;
import java.util.List;
import java.util.Map;

public final class MemoryGrandReport {
    private MemoryGrandReport() {
    }

    public static String generateGrandReport(MemorySystem memory, String healthStatus, List<String> achievements, String mood) {
        if (memory == null) {
            return "";
        }
        Map<String, Integer> distribution = memory.getTypeDistribution();
        String topType = distribution.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("none");
        return "memory:grand_report:events=" + memory.getTotalCount()
            + ":top_type=" + topType
            + ":health=" + sanitize(healthStatus)
            + ":achievements=" + (achievements == null ? 0 : achievements.size())
            + ":mood=" + sanitize(mood);
    }

    private static String sanitize(String value) {
        return value == null || value.isBlank()
            ? "none"
            : value.toLowerCase(java.util.Locale.ROOT).replace(':', '_').replace(' ', '_');
    }
}
