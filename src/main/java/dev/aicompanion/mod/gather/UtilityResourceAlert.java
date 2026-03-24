package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

final class UtilityResourceAlert {
    static final int RESOURCE_LOW_THRESHOLD = 4;
    static final Map<String, Integer> ALERT_THRESHOLDS = java.util.Map.of(
        "food", 16,
        "wood", 32,
        "stone", 32,
        "iron", 16
    );

    String firstLow(Map<String, Integer> resources) {
        Map<String, Integer> safeResources = resources == null ? Map.of() : new LinkedHashMap<>(resources);
        for (String key : java.util.List.of("wood", "stone", "iron", "food")) {
            if (safeResources.getOrDefault(key, 0) <= ALERT_THRESHOLDS.getOrDefault(key, RESOURCE_LOW_THRESHOLD)) {
                return key;
            }
        }
        return "";
    }

    String emitCode(String itemId, int count) {
        return "survival:resource_low:item=" + normalize(itemId) + ":count=" + Math.max(0, count);
    }

    String emitCode(String itemId, int count, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "survival:resource_low:item=" + normalize(itemId)
            + ":count=" + Math.max(0, count)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + resourceMode(normalizedContext, count)
            + ":focus=" + resourceFocus(normalizedContext, itemId);
    }

    private String resourceMode(String context, int count) {
        if (count <= RESOURCE_LOW_THRESHOLD || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "monitor";
    }

    private String resourceFocus(String context, String itemId) {
        String normalizedItem = normalize(itemId);
        if ("food".equals(normalizedItem) || containsAny(context, "hunger", "food")) {
            return "food";
        }
        if (containsAny(context, "return", "travel", "route")) {
            return "travel";
        }
        return normalizedItem;
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String itemId) {
        return itemId == null || itemId.isBlank() ? "resource" : itemId.toLowerCase(Locale.ROOT);
    }
}
