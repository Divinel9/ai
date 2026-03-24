package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilityFallbackFinder {
    String chooseFallback(String action, boolean nearbyAlternative, boolean canCraft) {
        if (nearbyAlternative) {
            return "nearest";
        }
        if (canCraft) {
            return "craft";
        }
        return "none";
    }

    String chooseFallback(String action, boolean nearbyAlternative, boolean canCraft, String context, int failureCount) {
        String normalizedAction = normalize(action);
        String normalizedContext = normalize(context);
        if (containsAny(normalizedContext, "critical", "unsafe", "danger")) {
            return "retreat";
        }
        if ("use_bed".equals(normalizedAction) && containsAny(normalizedContext, "night", "phantom", "sleep")) {
            return "shelter";
        }
        if (("fuel_furnace".equals(normalizedAction) || containsAny(normalizedContext, "fuel", "furnace", "smelt")) && canCraft) {
            return "refuel";
        }
        if (nearbyAlternative) {
            return "nearest";
        }
        if (canCraft) {
            return "craft";
        }
        if (Math.max(0, failureCount) >= 3) {
            return "reset_route";
        }
        return "none";
    }

    String emitCode(String action, String fallback) {
        return "utility:fallback:action=" + normalize(action) + ":mode=" + normalize(fallback);
    }

    String emitCode(String action, String fallback, String context, int failureCount) {
        String normalizedAction = normalize(action);
        String normalizedFallback = normalize(fallback);
        String normalizedContext = normalize(context);
        return "utility:fallback:action=" + normalizedAction
            + ":mode=" + normalizedFallback
            + ":pressure=" + Math.max(0, failureCount)
            + ":focus=" + fallbackFocus(normalizedAction, normalizedContext)
            + ":reason=" + fallbackReason(normalizedFallback, normalizedContext);
    }

    private String fallbackFocus(String action, String context) {
        if ("fuel_furnace".equals(action) || containsAny(context, "fuel", "furnace", "smelt")) {
            return "fuel";
        }
        if ("use_bed".equals(action) || containsAny(context, "night", "sleep", "phantom")) {
            return "sleep";
        }
        if ("ring_bell".equals(action) || "toggle_block".equals(action) || containsAny(context, "redstone", "bell", "alarm")) {
            return "interaction";
        }
        return "general";
    }

    private String fallbackReason(String fallback, String context) {
        if ("retreat".equals(fallback)) {
            return "danger";
        }
        if ("refuel".equals(fallback)) {
            return "supply";
        }
        if ("shelter".equals(fallback)) {
            return "night";
        }
        if ("nearest".equals(fallback)) {
            return "poi";
        }
        if ("craft".equals(fallback)) {
            return "craft";
        }
        if (containsAny(context, "missing", "no_target", "blocked")) {
            return "missing";
        }
        return "none";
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
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }
}
