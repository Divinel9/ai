package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class UtilityPriorityManager {
    static final int DEFAULT_PRIORITY = 35;
    static final int HIGH_PRIORITY = 70;
    static final int CRITICAL_PRIORITY = 90;
    private final Map<String, Integer> priorities = new HashMap<>();

    void setPriority(String task, int priority) {
        priorities.put(normalize(task), Math.max(0, priority));
    }

    String getNextTask(Map<String, Integer> tasks) {
        Map<String, Integer> source = tasks == null || tasks.isEmpty() ? priorities : tasks;
        return source.entrySet().stream()
            .max(Map.Entry.<String, Integer>comparingByValue()
                .thenComparing(Map.Entry.comparingByKey(Comparator.naturalOrder())))
            .map(Map.Entry::getKey)
            .orElse("utility");
    }

    int adjustPriority(String task, int delta) {
        String key = normalize(task);
        int updated = Math.max(0, priorities.getOrDefault(key, 0) + delta);
        priorities.put(key, updated);
        return updated;
    }

    String emitCode(String topPriority, int score) {
        return "utility:priority:top=" + normalize(topPriority) + ":score=" + Math.max(0, score);
    }

    String emitCode(String topPriority, int score, int failureCount, String context) {
        String normalizedPriority = normalize(topPriority);
        String normalizedContext = normalize(context);
        Map<String, Integer> activePriorities = new HashMap<>(priorities);
        int pressure = Math.min(40, Math.max(0, failureCount) * 10);
        int actionWeight = basePriority(normalizedPriority);
        int contextWeight = contextPriority(normalizedContext);
        int effectiveScore = Math.min(100, Math.max(0, score) + pressure + contextWeight);
        activePriorities.put(normalizedPriority, Math.max(actionWeight, effectiveScore));
        String focus = suggestFocus(normalizedPriority, normalizedContext);
        if (!focus.equals(normalizedPriority)) {
            activePriorities.put(focus, Math.max(basePriority(focus), actionWeight + contextWeight + pressure));
        }
        String nextTask = getNextTask(activePriorities);
        return "utility:priority:top=" + nextTask
            + ":current=" + normalizedPriority
            + ":score=" + effectiveScore
            + ":pressure=" + pressure
            + ":focus=" + focus
            + ":next=" + nextTask
            + ":mode=" + priorityMode(effectiveScore, normalizedContext);
    }

    private int basePriority(String task) {
        return switch (normalize(task)) {
            case "survival_check", "use_bed" -> HIGH_PRIORITY;
            case "fuel_furnace", "smelt", "smelt_items" -> 60;
            case "toggle_block", "ring_bell", "use_jukebox" -> 50;
            default -> DEFAULT_PRIORITY;
        };
    }

    private int contextPriority(String context) {
        if (context == null || context.isBlank()) {
            return 0;
        }
        if (containsAny(context, "critical", "unsafe", "danger", "lava", "warden", "wither", "void")) {
            return 35;
        }
        if (containsAny(context, "failure", "failed", "error", "invalid", "missing", "no_target", "blocked")) {
            return 20;
        }
        if (containsAny(context, "low", "empty", "night", "storm", "phantom", "fuel")) {
            return 10;
        }
        return 0;
    }

    private String suggestFocus(String currentAction, String context) {
        if (containsAny(context, "critical", "unsafe", "danger", "lava", "void", "warden", "wither")) {
            return "survival_check";
        }
        if (containsAny(context, "night", "sleep", "phantom", "bed")) {
            return "use_bed";
        }
        if (containsAny(context, "fuel", "smelt", "furnace", "low_supply", "empty")) {
            return "fuel_furnace";
        }
        if (containsAny(context, "bell", "raid", "pillager", "alarm")) {
            return "ring_bell";
        }
        if (containsAny(context, "redstone", "lever", "button", "state_invalid")) {
            return "toggle_block";
        }
        if (containsAny(context, "jukebox", "disc", "music")) {
            return "use_jukebox";
        }
        return normalize(currentAction);
    }

    private String priorityMode(int score, String context) {
        if (score >= CRITICAL_PRIORITY || containsAny(context, "critical", "unsafe", "danger")) {
            return "critical";
        }
        if (score >= HIGH_PRIORITY || containsAny(context, "failure", "failed", "error", "invalid", "missing", "no_target", "blocked")) {
            return "elevated";
        }
        return "steady";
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
