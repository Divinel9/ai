package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

final class FarmingLaborScheduler {
    static final int LABOR_TICKS_PER_TASK = 200;

    record ScheduledFarmTask(String taskType, long scheduledTick) {}

    List<ScheduledFarmTask> scheduleFarmTasks(List<String> pendingTasks, long currentTick) {
        List<String> tasks = pendingTasks == null ? List.of() : pendingTasks;
        List<ScheduledFarmTask> scheduled = new ArrayList<>(tasks.size());
        long tick = Math.max(0L, currentTick);
        for (String task : prioritize(tasks)) {
            scheduled.add(new ScheduledFarmTask(task, tick));
            tick += LABOR_TICKS_PER_TASK;
        }
        return List.copyOf(scheduled);
    }

    private List<String> prioritize(List<String> tasks) {
        return tasks.stream()
            .filter(task -> task != null && !task.isBlank())
            .sorted(Comparator.comparingInt(this::priority).thenComparing(String::compareTo))
            .toList();
    }

    private int priority(String task) {
        String normalized = task.toLowerCase(java.util.Locale.ROOT);
        if (normalized.contains("harvest")) {
            return 0;
        }
        if (normalized.contains("replant") || normalized.contains("plant")) {
            return 1;
        }
        if (normalized.contains("irrigation") || normalized.contains("water")) {
            return 2;
        }
        return 3;
    }
}
