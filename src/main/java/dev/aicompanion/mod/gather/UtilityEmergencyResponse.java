package dev.aicompanion.mod.gather;

import java.util.Map;

final class UtilityEmergencyResponse {
    static final String EMERGENCY_TOOL_BREAK = "utility.emergency.tool_break";
    static final double EXPLOSION_FLEE_RANGE = 10.0D;
    static final double FIRE_RESPONSE_RANGE = 5.0D;

    String handleEmergency(String emergencyType, Map<String, Integer> inventory) {
        { String __r = handleEmergency(emergencyType, inventory, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String handleEmergency(String emergencyType, Map<String, Integer> inventory, String context, int failureCount) {
        Map<String, Integer> safeInventory = inventory == null ? Map.of() : inventory;
        String normalized = emergencyType == null || emergencyType.isBlank() ? EMERGENCY_TOOL_BREAK : emergencyType.toLowerCase(java.util.Locale.ROOT);
        String action;
        if (normalized.contains("fire")) {
            action = safeInventory.getOrDefault("water_bucket", 0) > 0 ? "extinguish" : "retreat";
        } else if (normalized.contains("explosion") || normalized.contains("creeper")) {
            action = "flee";
        } else if (safeInventory.getOrDefault("backup_tool", 0) > 0) {
            action = "swap";
        } else {
            action = "craft";
        }
        String normalizedContext = normalize(context);
        return "utility:emergency:type="
            + normalized
            + ":action="
            + action
            + ":pressure="
            + Math.max(0, failureCount)
            + ":mode="
            + emergencyMode(normalizedContext, normalized)
            + ":focus="
            + emergencyFocus(normalizedContext, action);
    }

    private String emergencyMode(String context, String type) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        if (type.contains("fire") || type.contains("explosion") || type.contains("creeper")) {
            return "evade";
        }
        return "stabilize";
    }

    private String emergencyFocus(String context, String action) {
        if ("extinguish".equals(action)) {
            return "fire";
        }
        if ("flee".equals(action) || "retreat".equals(action)) {
            return "escape";
        }
        if (containsAny(context, "night", "sleep", "bed")) {
            return "shelter";
        }
        return "recovery";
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
        return value == null || value.isBlank() ? "utility" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
