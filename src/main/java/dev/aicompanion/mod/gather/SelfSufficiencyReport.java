package dev.aicompanion.mod.gather;

final class SelfSufficiencyReport {
    static final double FOOD_WEIGHT = 0.4D;
    static final double EQUIP_WEIGHT = 0.3D;
    static final double RESOURCE_WEIGHT = 0.3D;

    SurvivalReport generateReport(int foodScore, int equipScore, int resourceScore) {
        int overall = (int) Math.round(foodScore * FOOD_WEIGHT + equipScore * EQUIP_WEIGHT + resourceScore * RESOURCE_WEIGHT);
        return new SurvivalReport(overall, clamp(foodScore), clamp(equipScore), clamp(resourceScore));
    }

    String toStatusCode(SurvivalReport report) {
        { String __r = toStatusCode(report, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String toStatusCode(SurvivalReport report, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "survival:report:score=" + report.overallScore()
            + ":food=" + report.foodScore()
            + ":equip=" + report.equipScore()
            + ":resource=" + report.resourceScore()
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + reportMode(normalizedContext, report.overallScore())
            + ":focus=" + reportFocus(normalizedContext);
    }

    private int clamp(int value) {
        return Math.max(0, Math.min(100, value));
    }

    private String reportMode(String context, int overallScore) {
        if (overallScore < 40 || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "steady";
    }

    private String reportFocus(String context) {
        if (containsAny(context, "food", "farm", "harvest", "hunger")) {
            return "food";
        }
        if (containsAny(context, "night", "sleep", "bed")) {
            return "base";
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
