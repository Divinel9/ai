package dev.aicompanion.mod.task;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

public final class TaskCostEstimator {
    static final int DEFAULT_COST = 200;
    static final int COST_WINDOW = 5;
    private final Map<String, Deque<Integer>> executionTimes = new HashMap<>();

    public record TaskCost(int timeTicks, int resourceUnits) {
        public TaskCost {
            timeTicks = Math.max(0, timeTicks);
            resourceUnits = Math.max(0, resourceUnits);
        }
    }

    public void recordExecution(String taskType, int ticks) {
        if (taskType == null || taskType.isBlank()) {
            return;
        }
        Deque<Integer> samples = this.executionTimes.computeIfAbsent(taskType, ignored -> new ArrayDeque<>());
        samples.addLast(Math.max(0, ticks));
        while (samples.size() > COST_WINDOW) {
            samples.removeFirst();
        }
    }

    public int estimateCost(String taskType) {
        Deque<Integer> samples = this.executionTimes.get(taskType);
        if (samples == null || samples.isEmpty()) {
            return DEFAULT_COST;
        }
        return (int) Math.round(samples.stream().mapToInt(Integer::intValue).average().orElse(DEFAULT_COST));
    }

    public TaskCost estimateCost(CompanionTask task) {
        if (task == null) {
            return new TaskCost(DEFAULT_COST, 0);
        }
        int time = estimateCost(task.actionId());
        int resources = task.params().size();
        return new TaskCost(time, resources);
    }
}
