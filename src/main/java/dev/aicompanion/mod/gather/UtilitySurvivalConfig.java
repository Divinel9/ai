package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

final class UtilitySurvivalConfig {
    private final Map<String, Double> thresholds = new LinkedHashMap<>();

    UtilitySurvivalConfig() {
        this.thresholds.put("auto_eat", 14.0D);
        this.thresholds.put("danger_health", 0.25D);
        this.thresholds.put("night_hostiles", 4.0D);
    }

    void setThreshold(String key, double value) {
        if (key == null || key.isBlank()) {
            return;
        }
        this.thresholds.put(key.toLowerCase(Locale.ROOT), value);
    }

    double threshold(String key) {
        if (key == null || key.isBlank()) {
            return 0.0D;
        }
        return this.thresholds.getOrDefault(key.toLowerCase(Locale.ROOT), 0.0D);
    }

    String emitCode() {
        return "survival:config:auto_eat=" + this.thresholds.getOrDefault("auto_eat", 14.0D)
            + ":danger=" + this.thresholds.getOrDefault("danger_health", 0.25D)
            + ":night=" + this.thresholds.getOrDefault("night_hostiles", 4.0D);
    }

    String emitCode(String currentEvent) {
        { String __r = emitCode(currentEvent, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String emitCode(String currentEvent, String context, int failureCount) {
        String normalizedEvent = currentEvent == null ? "" : currentEvent.toLowerCase(Locale.ROOT);
        String normalizedContext = normalize(context);
        String focus = focusedThreshold(normalizedEvent);
        return "survival:config:auto_eat=" + this.thresholds.getOrDefault("auto_eat", 14.0D)
            + ":danger=" + this.thresholds.getOrDefault("danger_health", 0.25D)
            + ":night=" + this.thresholds.getOrDefault("night_hostiles", 4.0D)
            + ":focus="
            + focus
            + ":value="
            + threshold(focus)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + configMode(normalizedContext, focus)
            + ":target=" + configTarget(normalizedContext, focus);
    }

    private String focusedThreshold(String currentEvent) {
        if (currentEvent == null || currentEvent.isBlank()) {
            return "auto_eat";
        }
        if (currentEvent.contains("lava") || currentEvent.contains("fall") || currentEvent.contains("warden") || currentEvent.contains("unsafe")) {
            return "danger_health";
        }
        if (currentEvent.contains("night") || currentEvent.contains("phantom") || currentEvent.contains("sleep")) {
            return "night_hostiles";
        }
        return "auto_eat";
    }

    private String configMode(String context, String focus) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "danger_health".equals(focus) || "night_hostiles".equals(focus) ? "guard" : "tune";
    }

    private String configTarget(String context, String focus) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "food", "farm", "harvest", "hunger")) {
            return "food";
        }
        return focus;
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
