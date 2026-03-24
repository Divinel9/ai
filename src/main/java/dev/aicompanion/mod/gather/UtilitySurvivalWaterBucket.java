package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;

final class UtilitySurvivalWaterBucket {
    static final int WATER_BUCKET_MIN = 1;

    String ensureWaterBucket(Map<String, Integer> inventory) {
        { String __r = ensureWaterBucket(inventory, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String ensureWaterBucket(Map<String, Integer> inventory, String context, int failureCount) {
        int buckets = inventory == null ? 0 : Math.max(0, inventory.getOrDefault("water_bucket", 0));
        String status = buckets >= WATER_BUCKET_MIN ? "ready" : "craft";
        String normalizedContext = normalize(context);
        return "survival:water_bucket:count=" + buckets
            + ":status=" + status
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + waterMode(normalizedContext, status)
            + ":focus=" + waterFocus(normalizedContext);
    }

    private String waterMode(String context, String status) {
        if ("craft".equals(status) && containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "craft".equals(status) ? "prepare" : "ready";
    }

    private String waterFocus(String context) {
        if (containsAny(context, "lava", "fire", "fall")) {
            return "hazard";
        }
        if (containsAny(context, "return", "route", "travel")) {
            return "travel";
        }
        return "bucket";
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

    private String normalize(String value) {
        return value == null || value.isBlank() ? "survival" : value.toLowerCase(Locale.ROOT);
    }
}
