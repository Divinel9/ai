package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilitySurvivalEndermanPrevention {
    static final String PUMPKIN_HEAD = "carved_pumpkin";

    String preventEndermanAggro(boolean isLookingAtFace, boolean wearsPumpkin) {
        { String __r = preventEndermanAggro(isLookingAtFace, wearsPumpkin, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String preventEndermanAggro(boolean isLookingAtFace, boolean wearsPumpkin, String context, int failureCount) {
        String action = wearsPumpkin ? "safe" : (isLookingAtFace ? "look_down" : "avoid_stare");
        String normalizedContext = normalize(context);
        return "survival:enderman:action=" + action
            + ":pumpkin=" + wearsPumpkin
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + threatMode(normalizedContext, action)
            + ":focus=" + threatFocus(normalizedContext, wearsPumpkin);
    }

    private String threatMode(String context, String action) {
        if (!"safe".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "avoid";
    }

    private String threatFocus(String context, boolean wearsPumpkin) {
        if (wearsPumpkin) {
            return "pumpkin";
        }
        if (containsAny(context, "enderman", "stare", "ender")) {
            return "vision";
        }
        return "discipline";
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
