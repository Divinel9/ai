package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class EmergencyKit {
    static final Map<String, Integer> KIT_REQUIREMENTS = new LinkedHashMap<>();

    static {
        KIT_REQUIREMENTS.put("food", 5);
        KIT_REQUIREMENTS.put("torch", 10);
        KIT_REQUIREMENTS.put("pickaxe", 1);
        KIT_REQUIREMENTS.put("sword", 1);
        KIT_REQUIREMENTS.put("golden_apple", 1);
    }

    List<String> checkKit(Map<String, Integer> inventory) {
        Map<String, Integer> safeInventory = inventory == null ? Map.of() : inventory;
        return KIT_REQUIREMENTS.entrySet().stream()
            .filter(entry -> safeInventory.getOrDefault(entry.getKey(), 0) < entry.getValue())
            .map(Map.Entry::getKey)
            .toList();
    }

    boolean isKitComplete(Map<String, Integer> inventory) {
        return checkKit(inventory).isEmpty();
    }

    String emitKitCode(List<String> missing) {
        { String __r = emitKitCode(missing, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String emitKitCode(List<String> missing, String context, int failureCount) {
        List<String> safeMissing = missing == null ? List.of() : missing;
        String normalizedContext = normalize(context);
        return "survival:kit:missing=" + (safeMissing.isEmpty() ? "none" : String.join(",", safeMissing))
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + kitMode(normalizedContext, safeMissing)
            + ":focus=" + kitFocus(normalizedContext, safeMissing);
    }

    private String kitMode(String context, List<String> missing) {
        if (!missing.isEmpty() && containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (!missing.isEmpty() && containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return missing.isEmpty() ? "ready" : "prepare";
    }

    private String kitFocus(String context, List<String> missing) {
        if (missing.contains("golden_apple") || containsAny(context, "hostile", "raid", "phantom")) {
            return "combat";
        }
        if (missing.contains("food") || containsAny(context, "food", "hunger")) {
            return "food";
        }
        if (containsAny(context, "night", "sleep", "bed")) {
            return "shelter";
        }
        return missing.isEmpty() ? "kit" : missing.get(0);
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
