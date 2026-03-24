package dev.aicompanion.mod.gather;

final class UtilitySurvivalManager {
    static final int SURVIVAL_TICK_INTERVAL = 10;

    String emitCode(String scoreStatus, String foodStatus, String eventStatus, String configStatus) {
        String eventSummary = extractEventSummary(eventStatus);
        return "survival:system:score=" + extract(scoreStatus, "survival:score=", "0")
            + ":food=" + extract(foodStatus, "survival:food_security:level=", "safe")
            + ":events=" + eventSummary
            + ":config=" + extract(configStatus, "survival:config:auto_eat=", "14.0");
    }

    String emitCode(String scoreStatus, String foodStatus, String eventStatus, String configStatus, String context, int failureCount) {
        String eventSummary = extractEventSummary(eventStatus);
        String normalizedContext = normalize(context);
        return "survival:system:score=" + extract(scoreStatus, "survival:score=", "0")
            + ":food=" + extract(foodStatus, "survival:food_security:level=", "safe")
            + ":events=" + eventSummary
            + ":config=" + extract(configStatus, "survival:config:auto_eat=", "14.0")
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + systemMode(normalizedContext)
            + ":focus=" + systemFocus(normalizedContext);
    }

    private String extract(String status, String prefix, String fallback) {
        if (status == null || status.isBlank()) {
            return fallback;
        }
        int index = status.indexOf(prefix);
        if (index < 0) {
            return fallback;
        }
        return status.substring(index + prefix.length());
    }

    private String extractEventSummary(String eventStatus) {
        String raw = extract(eventStatus, "survival:event_bus:size=", "0:latest=none");
        String[] parts = raw.split(":latest=", 2);
        String count = parts.length > 0 ? parts[0] : "0";
        String latest = parts.length > 1 ? parts[1].split(":latest_tick=", 2)[0] : "none";
        return count + "_" + latest;
    }

    private String systemMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "monitor";
    }

    private String systemFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "food", "farm", "harvest", "hunger")) {
            return "supplies";
        }
        return "survival";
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
        return value == null || value.isBlank() ? "survival" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
