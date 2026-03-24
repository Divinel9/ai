package dev.aicompanion.mod.task.learning;

import java.util.Comparator;
import java.util.Map;
import java.util.stream.Collectors;

public final class LearningProgressData {
    public static final int PROGRESS_SUMMARY_MAX_SKILLS = 10;

    public String toStatusCode(Map<String, Integer> skillLevels, Map<String, Float> confidences) {
        if (skillLevels == null || skillLevels.isEmpty()) {
            return "learning:progress:skills=0";
        }
        String summary = skillLevels.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()).thenComparing(Map.Entry.comparingByKey()))
            .limit(PROGRESS_SUMMARY_MAX_SKILLS)
            .map(entry -> normalize(entry.getKey())
                + "="
                + entry.getValue()
                + "@"
                + Math.round(confidences == null ? 0.0f : confidences.getOrDefault(entry.getKey(), 0.0f) * 100.0f))
            .collect(Collectors.joining(","));
        return "learning:progress:skills=" + skillLevels.size() + ":top=" + summary;
    }

    private static String normalize(String skillName) {
        return skillName == null ? "unknown" : skillName.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
