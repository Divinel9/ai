package dev.aicompanion.mod.gather;

final class UtilityShelterUrgencyScorer {
    static final int URGENCY_CRITICAL = 100;
    private static final long NIGHT_START = 12542L;

    int scoreShelterUrgency(long worldTime, boolean hasHostilesNearby, double health) {
        int score = Math.floorMod(worldTime, 24000L) >= NIGHT_START ? 40 : 10;
        if (hasHostilesNearby) {
            score += 35;
        }
        if (health <= 6.0D) {
            score += 30;
        } else if (health <= 12.0D) {
            score += 15;
        }
        return Math.max(0, Math.min(URGENCY_CRITICAL, score));
    }

    String emitCode(int urgency) {
        { String __r = emitCode(urgency, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String emitCode(int urgency, String context, int failureCount) {
        int clampedUrgency = Math.max(0, Math.min(URGENCY_CRITICAL, urgency));
        String normalizedContext = normalize(context);
        return "survival:shelter_urgency:score=" + clampedUrgency
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + shelterMode(normalizedContext, clampedUrgency)
            + ":focus=" + shelterFocus(normalizedContext);
    }

    private String shelterMode(String context, int urgency) {
        if (urgency >= 90 || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return urgency >= 60 ? "prepare" : "monitor";
    }

    private String shelterFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed", "phantom")) {
            return "sleep";
        }
        if (containsAny(context, "hostile", "raid", "warden")) {
            return "escape";
        }
        return "shelter";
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
