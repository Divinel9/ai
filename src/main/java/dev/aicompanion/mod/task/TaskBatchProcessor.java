package dev.aicompanion.mod.task;

import java.util.ArrayList;
import java.util.List;

public final class TaskBatchProcessor {
    private final TaskWeightCalculator weightCalculator = new TaskWeightCalculator();

    public List<TaskBatch> createBatches(List<CompanionTask> tasks, int batchSize) {
        List<CompanionTask> safeTasks = TaskSurfaceSupport.safeTasks(tasks);
        int safeBatchSize = Math.max(1, batchSize);
        List<TaskBatch> batches = new ArrayList<>();
        for (int index = 0; index < safeTasks.size(); index += safeBatchSize) {
            List<CompanionTask> batch = safeTasks.subList(index, Math.min(safeTasks.size(), index + safeBatchSize));
            int weight = batch.stream().mapToInt(task -> this.weightCalculator.calculate(task, null)).sum();
            batches.add(new TaskBatch(List.copyOf(batch), weight, "task:batch:size=" + batch.size() + ":weight=" + weight));
        }
        return List.copyOf(batches);
    }

    public record TaskBatch(List<CompanionTask> tasks, int totalWeight, String statusCode) {
        public TaskBatch {
            tasks = tasks == null ? List.of() : List.copyOf(tasks);
            totalWeight = Math.max(0, totalWeight);
            statusCode = statusCode == null ? "" : statusCode;
        }
    }
}
