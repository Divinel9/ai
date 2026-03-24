package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;

final class UtilitySurvivalCaveSpiderPoison {
    static final int CAVE_SPIDER_POISON_DURATION = 300;

    String respondToCaveSpiderPoison(boolean isPoisoned, Map<String, Integer> inventory) {
        { String __r = respondToCaveSpiderPoison(isPoisoned, inventory, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String respondToCaveSpiderPoison(boolean isPoisoned, Map<String, Integer> inventory, String context, int failureCount) {
        int milk = inventory == null ? 0 : Math.max(0, inventory.getOrDefault("milk_bucket", 0));
        int honey = inventory == null ? 0 : Math.max(0, inventory.getOrDefault("honey_bottle", 0));
        String action = !isPoisoned ? "clear" : (milk > 0 ? "milk" : (honey > 0 ? "honey" : "retreat"));
        String normalizedContext = normalize(context);
        return "survival:cave_spider_poison:poisoned=" + isPoisoned
            + ":duration=" + CAVE_SPIDER_POISON_DURATION
            + ":action=" + action
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + threatMode(normalizedContext, action)
            + ":focus=" + threatFocus(normalizedContext);
    }

    private String threatMode(String context, String action) {
        if ("retreat".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "cure";
    }

    private String threatFocus(String context) {
        if (containsAny(context, "poison", "cave_spider", "honey")) {
            return "cure";
        }
        return "effect";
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
