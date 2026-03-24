package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;

final class UtilitySurvivalArmorAlert {
    static final int ARMOR_CRITICAL_PERCENT = 10;

    String checkArmorStatus(Map<String, Integer> armorDurabilities) {
        { String __r = checkArmorStatus(armorDurabilities, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String checkArmorStatus(Map<String, Integer> armorDurabilities, String context, int failureCount) {
        if (armorDurabilities == null || armorDurabilities.isEmpty()) {
            return "survival:armor:critical=none:percent=100:pressure=" + Math.max(0, failureCount) + ":mode=steady:focus=armor";
        }
        String critical = "none";
        int lowest = 100;
        for (Map.Entry<String, Integer> entry : armorDurabilities.entrySet()) {
            int value = Math.max(0, entry.getValue());
            if (value < lowest) {
                lowest = value;
                critical = entry.getKey();
            }
        }
        String normalizedContext = normalize(context);
        return "survival:armor:critical=" + critical
            + ":percent=" + lowest
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + armorMode(normalizedContext, lowest)
            + ":focus=" + armorFocus(normalizedContext);
    }

    private String armorMode(String context, int lowest) {
        if (lowest <= ARMOR_CRITICAL_PERCENT || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "monitor";
    }

    private String armorFocus(String context) {
        if (containsAny(context, "hostile", "raid", "warden", "phantom")) {
            return "combat";
        }
        if (containsAny(context, "night", "sleep", "bed")) {
            return "reserve";
        }
        return "armor";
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
