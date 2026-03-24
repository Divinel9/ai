package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilitySurvivalPiglinManagement {
    static final String GOLD_ARMOR_SLOT = "chestplate";

    String managePiglin(boolean wearsGold, boolean openedChest) {
        { String __r = managePiglin(wearsGold, openedChest, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String managePiglin(boolean wearsGold, boolean openedChest, String context, int failureCount) {
        String action = wearsGold && !openedChest ? "trade_safe" : (openedChest ? "deaggro" : "equip_gold");
        String normalizedContext = normalize(context);
        return "survival:piglin:gold=" + wearsGold
            + ":opened_chest=" + openedChest
            + ":action=" + action
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + piglinMode(normalizedContext, action)
            + ":focus=" + piglinFocus(normalizedContext);
    }

    private String piglinMode(String context, String action) {
        if ("deaggro".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "trade_safe".equals(action) ? "steady" : "prepare";
    }

    private String piglinFocus(String context) {
        if (containsAny(context, "gold", "barter", "piglin")) {
            return "barter";
        }
        if (containsAny(context, "nether", "fire", "lava")) {
            return "nether";
        }
        return "piglin";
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
