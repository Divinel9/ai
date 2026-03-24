package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;

final class UtilitySurvivalPoisonResponse {
    static final String EFFECT_POISON = "poison";

    String respondToPoison(String effectType, int duration, Map<String, Integer> inventory) {
        { String __r = respondToPoison(effectType, duration, inventory, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String respondToPoison(String effectType, int duration, Map<String, Integer> inventory, String context, int failureCount) {
        String safeEffectType = effectType == null || effectType.isBlank() ? EFFECT_POISON : effectType;
        int milk = inventory == null ? 0 : Math.max(0, inventory.getOrDefault("milk_bucket", 0));
        int honey = inventory == null ? 0 : Math.max(0, inventory.getOrDefault("honey_bottle", 0));
        String action = milk > 0 ? "milk" : (honey > 0 ? "honey" : "wait");
        String normalizedContext = normalize(context);
        return "survival:poison:type=" + safeEffectType
            + ":duration=" + Math.max(0, duration)
            + ":action=" + action
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + poisonMode(normalizedContext, action)
            + ":focus=" + poisonFocus(normalizedContext, action);
    }

    private String poisonMode(String context, String action) {
        if (!"wait".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "monitor";
    }

    private String poisonFocus(String context, String action) {
        if ("milk".equals(action) || "honey".equals(action)) {
            return "cure";
        }
        if (containsAny(context, "poison", "witch", "cave_spider")) {
            return "effect";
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
        return value == null || value.isBlank() ? "survival" : value.toLowerCase(Locale.ROOT);
    }
}
