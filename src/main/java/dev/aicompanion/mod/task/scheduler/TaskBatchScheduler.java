package dev.aicompanion.mod.task.scheduler;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TaskBatchScheduler {
    private static final double BATCH_DISTANCE_THRESHOLD = 16.0D;
    private static final int MAX_BATCH_SIZE = 10;

    public record TaskBatch(String batchType, List<String> taskIds, int totalCount) {
        public TaskBatch {
            batchType = batchType == null ? "" : batchType;
            taskIds = List.copyOf(taskIds == null ? List.of() : taskIds);
            totalCount = Math.max(0, totalCount);
        }
    }

    public List<TaskBatch> batch(List<String> taskIds, Map<String, String> taskTypes) {
        if (taskIds == null || taskIds.isEmpty()) {
            return List.of();
        }
        Map<String, List<String>> grouped = new LinkedHashMap<>();
        for (String taskId : taskIds) {
            String type = taskTypes == null ? "misc" : taskTypes.getOrDefault(taskId, "misc");
            grouped.computeIfAbsent(type, ignored -> new ArrayList<>()).add(taskId);
        }
        return grouped.entrySet().stream()
            .map(entry -> new TaskBatch(entry.getKey(), entry.getValue().subList(0, Math.min(MAX_BATCH_SIZE, entry.getValue().size())), Math.min(MAX_BATCH_SIZE, entry.getValue().size())))
            .toList();
    }

    public List<TaskBatch> batchTasks(List<CompanionTask> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return List.of();
        }
        List<String> ids = new ArrayList<>();
        Map<String, String> types = new LinkedHashMap<>();
        for (CompanionTask task : tasks) {
            if (task == null) {
                continue;
            }
            ids.add(task.id());
            types.put(task.id(), task.actionId());
        }
        return batch(ids, types);
    }

    public List<TaskBatch> optimizeByDistance(Map<String, net.minecraft.util.math.BlockPos> positions, List<CompanionTask> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return List.of();
        }
        List<CompanionTask> sorted = new ArrayList<>(tasks);
        sorted.sort(Comparator.comparing(task -> positions == null ? net.minecraft.util.math.BlockPos.ORIGIN : positions.getOrDefault(task.id(), net.minecraft.util.math.BlockPos.ORIGIN),
            Comparator.comparingInt(net.minecraft.util.math.BlockPos::getX).thenComparingInt(net.minecraft.util.math.BlockPos::getZ)));
        List<TaskBatch> batches = new ArrayList<>();
        List<String> current = new ArrayList<>();
        String currentType = "";
        net.minecraft.util.math.BlockPos anchor = null;
        for (CompanionTask task : sorted) {
            if (task == null) {
                continue;
            }
            net.minecraft.util.math.BlockPos pos = positions == null ? null : positions.get(task.id());
            boolean split = current.size() >= MAX_BATCH_SIZE
                || (!currentType.isBlank() && !currentType.equals(task.actionId()))
                || (anchor != null && pos != null && Math.sqrt(anchor.getSquaredDistance(pos)) > BATCH_DISTANCE_THRESHOLD);
            if (split && !current.isEmpty()) {
                batches.add(new TaskBatch(currentType, List.copyOf(current), current.size()));
                current.clear();
            }
            if (current.isEmpty()) {
                currentType = task.actionId();
                anchor = pos;
            }
            current.add(task.id());
        }
        if (!current.isEmpty()) {
            batches.add(new TaskBatch(currentType, List.copyOf(current), current.size()));
        }
        return List.copyOf(batches);
    }
}
