package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilityXpController {
    String getXpPlan(int currentLevel, String goalEnchant) {
        String goal = goalEnchant == null || goalEnchant.isBlank() ? "enchant" : goalEnchant.toLowerCase(Locale.ROOT);
        int reserve = reserveLevel(currentLevel);
        return "survival:xp_plan:goal=" + goal + ":reserve=" + reserve + ":current=" + Math.max(0, currentLevel);
    }

    String getOptimalUse(int level, boolean canEnchant, boolean canRepair) {
        if (canEnchant && level >= 30) {
            return "enchant";
        }
        if (canRepair && level >= 8) {
            return "repair";
        }
        return "bank";
    }

    boolean shouldGrind(int currentLevel, int targetLevel) {
        return Math.max(0, currentLevel) < Math.max(0, targetLevel);
    }

    int reserveLevel(int currentLevel) {
        return Math.max(5, Math.max(0, currentLevel) / 2);
    }

    boolean shouldBank(int currentLevel) {
        return currentLevel >= 10;
    }

    String emitCode(int currentLevel, int reserveLevel, String plan) {
        String normalizedPlan = plan == null || plan.isBlank() ? "enchant" : plan.toLowerCase(java.util.Locale.ROOT);
        return "survival:xp:current=" + Math.max(0, currentLevel)
            + ":reserve=" + Math.max(0, reserveLevel)
            + ":use=" + normalizedPlan;
    }

    String emitCode(int currentLevel, int reserveLevel, String plan, String context, int failureCount) {
        String normalizedPlan = plan == null || plan.isBlank() ? "enchant" : plan.toLowerCase(Locale.ROOT);
        String normalizedContext = normalize(context);
        return "survival:xp:current=" + Math.max(0, currentLevel)
            + ":reserve=" + Math.max(0, reserveLevel)
            + ":use=" + normalizedPlan
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + xpMode(normalizedContext)
            + ":focus=" + xpFocus(normalizedContext);
    }

    private String xpMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "reserve";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "bank";
    }

    private String xpFocus(String context) {
        if (containsAny(context, "repair", "enchant", "xp")) {
            return "maintenance";
        }
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        return "xp";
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
