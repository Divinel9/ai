package dev.aicompanion.mod.task.scheduler;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class MultiTaskScheduler {
    private static final int MAX_PARALLEL_TASKS = 3;
    private static final double PARALLEL_OVERHEAD_FACTOR = 1.2D;
    private static final long FAIRNESS_WINDOW_TICKS = 100L;
    private static final int MAX_CONSECUTIVE_SAME_PLAYER = 5;
    private static final double STARVATION_PREVENTION_BOOST = 0.3D;
    private static final boolean USE_SNAPSHOT_ITERATION = true;
    private static final int SNAPSHOT_MAX_SIZE = 100;
    private static final boolean CME_RECOVERY_ENABLED = true;
    private final Map<String, Integer> consecutiveRuns = new LinkedHashMap<>();

    public List<TaskEntry> schedule(List<TaskEntry> tasks) {
        try {
            List<TaskEntry> snapshot = snapshot(tasks);
            if (snapshot.isEmpty()) {
                return List.of();
            }
            return snapshot.stream()
                .filter(task -> task != null)
                .sorted(Comparator.comparingInt(TaskEntry::priority).reversed().thenComparingLong(TaskEntry::estimatedTicks))
                .toList();
        } catch (RuntimeException exception) {
            if (!CME_RECOVERY_ENABLED) {
                throw exception;
            }
            return List.of();
        }
    }

    public TaskEntry getNext(List<TaskEntry> scheduled) {
        return scheduled == null || scheduled.isEmpty() ? null : scheduled.get(0);
    }

    public List<TaskEntry> scheduleParallel(List<TaskEntry> tasks) {
        List<TaskEntry> ordered = schedule(tasks);
        if (ordered.isEmpty()) {
            return List.of();
        }
        List<TaskEntry> selected = new ArrayList<>();
        long totalTicks = 0L;
        for (TaskEntry entry : ordered) {
            if (entry == null || selected.size() >= MAX_PARALLEL_TASKS) {
                continue;
            }
            if (!selected.isEmpty() && wouldConflict(selected, entry)) {
                continue;
            }
            selected.add(new TaskEntry(entry.id(), entry.priority(), Math.round(entry.estimatedTicks() * PARALLEL_OVERHEAD_FACTOR), entry.params()));
            totalTicks += entry.estimatedTicks();
        }
        return List.copyOf(selected);
    }

    private boolean wouldConflict(List<TaskEntry> scheduled, TaskEntry candidate) {
        for (TaskEntry existing : scheduled) {
            if (existing.params().getOrDefault("category", "").equals(candidate.params().getOrDefault("category", "")) && existing.priority() == candidate.priority()) {
                return true;
            }
        }
        return false;
    }

    public List<TaskEntry> scheduleFair(List<TaskEntry> tasks, long currentTick) {
        try {
            List<TaskEntry> snapshot = snapshot(tasks);
            if (snapshot.isEmpty()) {
                return List.of();
            }
            return snapshot.stream()
                .filter(task -> task != null)
                .sorted((left, right) -> Double.compare(fairnessScore(right, currentTick), fairnessScore(left, currentTick)))
                .toList();
        } catch (RuntimeException exception) {
            if (!CME_RECOVERY_ENABLED) {
                throw exception;
            }
            return List.of();
        }
    }

    public TaskEntry getNextFair(List<TaskEntry> tasks, long currentTick) {
        List<TaskEntry> ordered = scheduleFair(tasks, currentTick);
        if (ordered.isEmpty()) {
            return null;
        }
        TaskEntry next = ordered.get(0);
        String ownerId = next.params().getOrDefault("player", "shared");
        this.consecutiveRuns.merge(ownerId, 1, Integer::sum);
        this.consecutiveRuns.entrySet().removeIf(entry -> !entry.getKey().equals(ownerId));
        return next;
    }

    private double fairnessScore(TaskEntry entry, long currentTick) {
        String ownerId = entry.params().getOrDefault("player", "shared");
        int sameOwnerRuns = this.consecutiveRuns.getOrDefault(ownerId, 0);
        double starvationBoost = entry.getAge(currentTick) >= FAIRNESS_WINDOW_TICKS ? STARVATION_PREVENTION_BOOST : 0.0D;
        double repeatPenalty = sameOwnerRuns >= MAX_CONSECUTIVE_SAME_PLAYER ? 1.0D : sameOwnerRuns * 0.1D;
        return entry.priority() + starvationBoost - repeatPenalty - entry.estimatedTicks() / 1000.0D;
    }

    private List<TaskEntry> snapshot(List<TaskEntry> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return List.of();
        }
        if (!USE_SNAPSHOT_ITERATION) {
            return tasks;
        }
        List<TaskEntry> snapshot = new ArrayList<>();
        for (TaskEntry task : tasks) {
            if (snapshot.size() >= SNAPSHOT_MAX_SIZE) {
                break;
            }
            snapshot.add(task);
        }
        return List.copyOf(snapshot);
    }
}
