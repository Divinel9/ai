package dev.aicompanion.mod.task.multitask;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TaskBatchingEngine {
    public static final float BATCH_SIMILARITY_THRESHOLD = 0.7f;

    public List<TaskBatch> createBatches(List<CompanionTask> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return List.of();
        }
        Map<String, List<String>> grouped = new LinkedHashMap<>();
        for (CompanionTask task : tasks) {
            if (task == null) {
                continue;
            }
            grouped.computeIfAbsent(task.actionId(), ignored -> new ArrayList<>()).add(task.id());
        }
        List<TaskBatch> batches = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : grouped.entrySet()) {
            float similarity = entry.getValue().size() > 1 ? 1.0f : BATCH_SIMILARITY_THRESHOLD;
            batches.add(new TaskBatch(entry.getKey(), entry.getValue(), similarity));
        }
        return List.copyOf(batches);
    }
}
