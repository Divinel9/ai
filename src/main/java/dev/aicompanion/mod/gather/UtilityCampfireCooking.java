package dev.aicompanion.mod.gather;

import java.util.List;

final class UtilityCampfireCooking {
    static final int CAMPFIRE_SLOTS = 4;

    String planCampfireCooking(List<String> rawFoods, int campfireSlots) {
        List<String> safeFoods = rawFoods == null ? List.of() : rawFoods.stream().limit(Math.max(0, campfireSlots)).map(this::normalize).toList();
        String first = safeFoods.isEmpty() ? "none" : safeFoods.getFirst();
        return "utility:campfire:slots=" + Math.min(CAMPFIRE_SLOTS, Math.max(0, campfireSlots))
            + ":foods=" + safeFoods.size()
            + ":first=" + first;
    }

    String planCampfireCooking(List<String> rawFoods, int campfireSlots, String context, int failureCount) {
        List<String> safeFoods = rawFoods == null ? List.of() : rawFoods.stream().limit(Math.max(0, campfireSlots)).map(this::normalize).toList();
        String first = safeFoods.isEmpty() ? "none" : safeFoods.getFirst();
        String normalizedContext = normalize(context);
        return "utility:campfire:slots=" + Math.min(CAMPFIRE_SLOTS, Math.max(0, campfireSlots))
            + ":foods=" + safeFoods.size()
            + ":first=" + first
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + campfireMode(normalizedContext)
            + ":focus=" + campfireFocus(normalizedContext);
    }

    private String campfireMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "secure";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "restock";
        }
        return "cook";
    }

    private String campfireFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "food", "campfire", "cook")) {
            return "food";
        }
        return "campfire";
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
        return value == null || value.isBlank() ? "food" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
