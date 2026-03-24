package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;
import java.util.Map;

final class UtilityResourceBudget {
    static final int BUDGET_SAFETY_MARGIN = 10;
    static final int IRON_MIN_RESERVE = 32;
    static final int GOLD_MIN_RESERVE = 16;
    static final int DIAMOND_MIN_RESERVE = 8;
    static final int WOOD_MIN_RESERVE = 64;

    String calculateBudget(Map<String, Integer> resources, List<String> plannedTasks) {
        Map<String, Integer> safeResources = resources == null ? Map.of() : resources;
        List<String> safeTasks = plannedTasks == null ? List.of() : plannedTasks;
        int total = safeResources.values().stream().mapToInt(Integer::intValue).sum();
        int required = safeTasks.size() * BUDGET_SAFETY_MARGIN;
        boolean safe = total >= required;
        return "utility:budget:resources=" + total + ":tasks=" + safeTasks.size() + ":safe=" + safe;
    }

    String calculateBudget(Map<String, Integer> resources, List<String> plannedTasks, String currentAction, int failureCount, String context) {
        Map<String, Integer> safeResources = resources == null ? Map.of() : resources;
        List<String> safeTasks = plannedTasks == null ? List.of() : plannedTasks;
        int total = safeResources.values().stream().mapToInt(Integer::intValue).sum();
        String normalizedAction = normalize(currentAction);
        String normalizedContext = normalize(context);
        int pressure = Math.max(0, failureCount);
        int reserveRisk = reserveRisk(safeResources, normalizedAction, normalizedContext);
        int required = safeTasks.size() * BUDGET_SAFETY_MARGIN + reserveRisk + pressure * 5;
        boolean safe = total >= required;
        return "utility:budget:resources="
            + total
            + ":tasks="
            + safeTasks.size()
            + ":required="
            + required
            + ":pressure="
            + pressure
            + ":focus="
            + budgetFocus(normalizedAction, normalizedContext)
            + ":risk="
            + reserveRisk
            + ":safe="
            + safe;
    }

    private int reserveRisk(Map<String, Integer> resources, String action, String context) {
        int risk = 0;
        risk += shortage(resources, "iron", IRON_MIN_RESERVE);
        risk += shortage(resources, "gold", GOLD_MIN_RESERVE);
        risk += shortage(resources, "diamond", DIAMOND_MIN_RESERVE);
        risk += shortage(resources, "wood", WOOD_MIN_RESERVE);
        if ("fuel_furnace".equals(action) || containsAny(context, "fuel", "furnace", "smelt", "low_supply")) {
            risk += shortage(resources, "wood", WOOD_MIN_RESERVE / 2);
        }
        if ("use_bed".equals(action) || containsAny(context, "night", "sleep", "phantom")) {
            risk += BUDGET_SAFETY_MARGIN;
        }
        if ("toggle_block".equals(action) || containsAny(context, "redstone", "lever", "button")) {
            risk += shortage(resources, "iron", IRON_MIN_RESERVE / 2);
        }
        return Math.max(0, risk);
    }

    private int shortage(Map<String, Integer> resources, String key, int reserve) {
        return Math.max(0, reserve - Math.max(0, resources.getOrDefault(key, 0)));
    }

    private String budgetFocus(String action, String context) {
        if ("fuel_furnace".equals(action) || containsAny(context, "fuel", "furnace", "smelt", "low_supply")) {
            return "fuel";
        }
        if ("use_bed".equals(action) || containsAny(context, "night", "sleep", "phantom")) {
            return "sleep";
        }
        if ("toggle_block".equals(action) || "ring_bell".equals(action) || containsAny(context, "redstone", "bell", "raid", "alarm")) {
            return "interaction";
        }
        return "general";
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
        return value == null || value.isBlank() ? "utility" : value.toLowerCase(Locale.ROOT);
    }
}
