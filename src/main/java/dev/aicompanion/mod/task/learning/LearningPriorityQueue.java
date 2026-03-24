package dev.aicompanion.mod.task.learning;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class LearningPriorityQueue {
    public static final int PRIORITY_QUEUE_MAX = 20;
    private final Map<String, Float> priorities = new LinkedHashMap<>();

    public String getHighestPriority(Map<String, Float> priorityMap) {
        Map<String, Float> source = priorityMap == null || priorityMap.isEmpty() ? this.priorities : priorityMap;
        return source.entrySet().stream()
            .max(Comparator.<Map.Entry<String, Float>>comparingDouble(entry -> sanitize(entry.getValue()))
                .thenComparing(entry -> normalize(entry.getKey())))
            .map(entry -> normalize(entry.getKey()))
            .orElse("");
    }

    public void updatePriority(String skillName, float priority) {
        String normalizedSkill = normalize(skillName);
        if (normalizedSkill.isBlank()) {
            return;
        }
        this.priorities.put(normalizedSkill, sanitize(priority));
        while (this.priorities.size() > PRIORITY_QUEUE_MAX) {
            String lowest = this.priorities.entrySet().stream()
                .min(Comparator.<Map.Entry<String, Float>>comparingDouble(entry -> sanitize(entry.getValue()))
                    .thenComparing(entry -> normalize(entry.getKey())))
                .map(Map.Entry::getKey)
                .orElse(null);
            if (lowest == null) {
                break;
            }
            this.priorities.remove(lowest);
        }
    }

    private static float sanitize(Float value) {
        return value == null ? 0.0f : Math.max(0.0f, value);
    }

    private static String normalize(String skillName) {
        return skillName == null ? "" : skillName.trim().toLowerCase(Locale.ROOT);
    }
}
