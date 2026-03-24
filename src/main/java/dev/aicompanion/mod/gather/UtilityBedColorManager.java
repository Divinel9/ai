package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Map;

final class UtilityBedColorManager {
    static final int BED_COLOR_VARIANTS = 16;

    private final Map<String, String> colorByPlayer = new LinkedHashMap<>();

    void assignBedColor(String playerName, String color) {
        if (this.colorByPlayer.size() >= BED_COLOR_VARIANTS && !this.colorByPlayer.containsKey(normalize(playerName))) {
            return;
        }
        this.colorByPlayer.put(normalize(playerName), normalize(color));
    }

    String getAssignedColor(String playerName) {
        return this.colorByPlayer.getOrDefault(normalize(playerName), "white");
    }

    String emitCode(String playerName) {
        return "utility:bed_color:player=" + normalize(playerName) + ":color=" + getAssignedColor(playerName);
    }

    String emitCode(String playerName, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:bed_color:player=" + normalize(playerName)
            + ":color=" + getAssignedColor(playerName)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + bedMode(normalizedContext)
            + ":focus=" + bedFocus(normalizedContext);
    }

    private String bedMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "secure";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "reassign";
        }
        return "assign";
    }

    private String bedFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "owner", "player")) {
            return "owner";
        }
        return "bed";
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
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
