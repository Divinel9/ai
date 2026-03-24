package dev.aicompanion.mod.task.learning;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class MaintenanceRequirementChecker {
    public static final long MAINTENANCE_INTERVAL_TICKS = 48000L;
    private static final int MIN_LEVEL_FOR_MAINTENANCE = 20;

    public List<String> checkMaintenanceNeeded(Map<String, Integer> skillLevels, Map<String, Long> lastUsedTicks, long currentTick) {
        if (skillLevels == null || skillLevels.isEmpty()) {
            return List.of();
        }
        Map<String, Long> safeLastUsedTicks = lastUsedTicks == null ? Map.of() : lastUsedTicks;
        long safeCurrentTick = Math.max(0L, currentTick);
        return skillLevels.entrySet().stream()
            .filter(entry -> Math.max(0, entry.getValue()) >= MIN_LEVEL_FOR_MAINTENANCE)
            .filter(entry -> safeCurrentTick - Math.max(0L, safeLastUsedTicks.getOrDefault(entry.getKey(), 0L)) >= MAINTENANCE_INTERVAL_TICKS)
            .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()).thenComparing(Map.Entry.comparingByKey()))
            .map(Map.Entry::getKey)
            .collect(Collectors.toUnmodifiableList());
    }
}
