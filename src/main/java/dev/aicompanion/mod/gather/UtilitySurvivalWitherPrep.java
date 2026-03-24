package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;
import java.util.Map;

final class UtilitySurvivalWitherPrep {
    static final int WITHER_PREP_GOLDEN_APPLES = 5;

    String prepareWitherFight(Map<String, Integer> inventory, List<String> enchantments) {
        { String __r = prepareWitherFight(inventory, enchantments, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String prepareWitherFight(Map<String, Integer> inventory, List<String> enchantments, String context, int failureCount) {
        int apples = count(inventory, "golden_apple");
        int milk = count(inventory, "milk_bucket");
        boolean hasPower = enchantments != null && enchantments.stream().anyMatch("smite"::equals);
        String status = apples >= WITHER_PREP_GOLDEN_APPLES && milk > 0 && hasPower ? "ready" : "prep_more";
        String normalizedContext = normalize(context);
        return "survival:wither:apples=" + apples
            + ":milk=" + milk
            + ":status=" + status
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + witherMode(normalizedContext, status)
            + ":focus=" + witherFocus(normalizedContext);
    }

    private int count(Map<String, Integer> inventory, String key) {
        return inventory == null ? 0 : Math.max(0, inventory.getOrDefault(key, 0));
    }

    private String witherMode(String context, String status) {
        if ("prep_more".equals(status) && containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "ready".equals(status) ? "ready" : "prepare";
    }

    private String witherFocus(String context) {
        if (containsAny(context, "wither", "soul_sand", "skull")) {
            return "boss";
        }
        if (containsAny(context, "milk", "golden_apple")) {
            return "supplies";
        }
        return "wither";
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
