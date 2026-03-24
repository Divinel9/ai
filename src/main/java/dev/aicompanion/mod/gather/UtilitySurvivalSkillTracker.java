package dev.aicompanion.mod.gather;

final class UtilitySurvivalSkillTracker {
    static final int SURVIVAL_XP_PER_LEVEL = 150;

    private int experience;

    void addExperience(String action, int amount) {
        this.experience += Math.max(0, amount);
    }

    int getLevel() {
        return this.experience / SURVIVAL_XP_PER_LEVEL;
    }

    String emitCode() {
        { String __r = emitCode("", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String emitCode(String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "survival:skill:xp=" + this.experience
            + ":level=" + getLevel()
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + skillMode(normalizedContext)
            + ":focus=" + skillFocus(normalizedContext);
    }

    private String skillMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "stabilize";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "grow";
    }

    private String skillFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "survival";
        }
        if (containsAny(context, "food", "farm", "harvest", "hunger")) {
            return "supplies";
        }
        return "skill";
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
