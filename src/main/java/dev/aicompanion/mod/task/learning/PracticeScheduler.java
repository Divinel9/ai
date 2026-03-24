package dev.aicompanion.mod.task.learning;

import java.util.Comparator;
import java.util.Map;
import java.util.Optional;

public final class PracticeScheduler {
    public static final long PRACTICE_REMINDER_TICKS = 36000L;

    public Optional<String> suggestPractice(Map<String, Integer> skillLevels, Map<String, Long> lastUsedTicks, long currentTick) {
        if (skillLevels == null || skillLevels.isEmpty() || lastUsedTicks == null) {
            return Optional.empty();
        }
        long safeCurrentTick = Math.max(0L, currentTick);
        return skillLevels.entrySet().stream()
            .filter(entry -> entry.getValue() != null && entry.getValue() > 0)
            .filter(entry -> safeCurrentTick - lastUsedTicks.getOrDefault(entry.getKey(), 0L) >= PRACTICE_REMINDER_TICKS)
            .min(Comparator.<Map.Entry<String, Integer>>comparingInt(Map.Entry::getValue)
                .thenComparing(entry -> lastUsedTicks.getOrDefault(entry.getKey(), 0L)))
            .map(entry -> "learning:practice:skill=" + normalize(entry.getKey()) + ":level=" + entry.getValue());
    }

    private static String normalize(String skillName) {
        return skillName == null || skillName.isBlank()
            ? "unknown"
            : skillName.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
