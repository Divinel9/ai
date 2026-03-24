package dev.aicompanion.mod.gather;

import java.util.Locale;

final class FoodSecurityReporter {
    enum SecurityLevel { SAFE, WARNING, CRITICAL }

    SecurityLevel assess(int reserve, int diversity, long forecast) {
        if (reserve < EmergencyFoodReserve.MIN_FOOD_RESERVE / 2 || diversity <= 1 || forecast < FoodConsumptionPredictor.URGENT_TICKS) {
            return SecurityLevel.CRITICAL;
        }
        if (reserve < EmergencyFoodReserve.MIN_FOOD_RESERVE || diversity < FoodDiversityManager.DIVERSITY_TARGET) {
            return SecurityLevel.WARNING;
        }
        return SecurityLevel.SAFE;
    }

    String emitCode(SecurityLevel level, int reserve, int diversity) {
        SecurityLevel normalized = level == null ? SecurityLevel.SAFE : level;
        return "food:security:level=" + normalized.name().toLowerCase(Locale.ROOT)
            + ":reserve=" + Math.max(0, reserve)
            + ":diversity=" + Math.max(0, diversity);
    }

    String emitSurvivalCode(SecurityLevel level) {
        SecurityLevel normalized = level == null ? SecurityLevel.SAFE : level;
        return "survival:food_security:level=" + normalized.name().toLowerCase(Locale.ROOT);
    }

    String emitSurvivalCode(SecurityLevel level, String context, int failureCount) {
        SecurityLevel normalized = level == null ? SecurityLevel.SAFE : level;
        String normalizedContext = normalize(context);
        return "survival:food_security:level=" + normalized.name().toLowerCase(Locale.ROOT)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + securityMode(normalized, normalizedContext)
            + ":focus=" + securityFocus(normalizedContext);
    }

    private String securityMode(SecurityLevel level, String context) {
        if (level == SecurityLevel.CRITICAL || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (level == SecurityLevel.WARNING || containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "steady";
    }

    private String securityFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "reserve";
        }
        if (containsAny(context, "farm", "harvest", "crop")) {
            return "farm";
        }
        return "food";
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
