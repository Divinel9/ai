package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;

final class UtilitySurvivalGoldenApple {
    static final int GOLDEN_APPLE_RESERVE_MIN = 2;
    static final double EMERGENCY_HEALTH_THRESHOLD = 4.0D;

    String checkGoldenAppleReserve(Map<String, Integer> inventory) {
        { String __r = checkGoldenAppleReserve(inventory, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String checkGoldenAppleReserve(Map<String, Integer> inventory, String context, int failureCount) {
        int apples = inventory == null ? 0 : Math.max(0, inventory.getOrDefault("golden_apple", 0));
        String status = apples >= GOLDEN_APPLE_RESERVE_MIN ? "stable" : "low";
        String normalizedContext = normalize(context);
        return "survival:golden_apple:count="
            + apples
            + ":status="
            + status
            + ":pressure="
            + Math.max(0, failureCount)
            + ":mode="
            + appleMode(normalizedContext, status)
            + ":focus="
            + appleFocus(normalizedContext);
    }

    private String appleMode(String context, String status) {
        if ("low".equals(status) && containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "low".equals(status) ? "restock" : "steady";
    }

    private String appleFocus(String context) {
        if (containsAny(context, "hostile", "raid", "warden", "phantom")) {
            return "combat";
        }
        if (containsAny(context, "night", "sleep", "bed")) {
            return "reserve";
        }
        return "food";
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
