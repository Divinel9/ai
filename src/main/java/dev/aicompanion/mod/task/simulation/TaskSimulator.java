package dev.aicompanion.mod.task.simulation;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class TaskSimulator {
    public SimulationResult simulate(String taskType, Map<String, Integer> resources) {
        List<String> missing = missingResources(taskType, resources);
        return new SimulationResult(estimatedTicks(taskType), estimateSuccessChance(taskType, resources), missing);
    }

    public SimulationResult simulate(CompanionTask task, Map<String, Integer> resources) {
        return simulate(task == null ? "" : task.actionId().toLowerCase(java.util.Locale.ROOT), resources);
    }

    public double estimateSuccessChance(String taskType, Map<String, Integer> resources) {
        List<String> missing = missingResources(taskType, resources);
        return missing.isEmpty() ? 0.9D : Math.max(0.1D, 0.9D - (missing.size() * 0.3D));
    }

    private long estimatedTicks(String taskType) {
        return switch (taskType == null ? "" : taskType) {
            case "mine" -> 200L;
            case "build" -> 400L;
            case "combat" -> 120L;
            default -> 300L;
        };
    }

    private List<String> missingResources(String taskType, Map<String, Integer> resources) {
        Map<String, Integer> available = resources == null ? Map.of() : resources;
        List<String> missing = new ArrayList<>();
        switch (taskType == null ? "" : taskType) {
            case "mine" -> require(available, "pickaxe", missing);
            case "build" -> require(available, "blocks", missing);
            case "combat" -> require(available, "weapon", missing);
            default -> {
            }
        }
        return List.copyOf(missing);
    }

    private void require(Map<String, Integer> resources, String key, List<String> missing) {
        if (resources.getOrDefault(key, 0) <= 0) {
            missing.add(key);
        }
    }

    public record SimulationResult(long estimatedTicks, double successChance, List<String> missingResources) {
        public SimulationResult {
            estimatedTicks = Math.max(0L, estimatedTicks);
            successChance = Math.max(0.0D, Math.min(1.0D, successChance));
            missingResources = List.copyOf(missingResources == null ? List.of() : missingResources);
        }
    }

    public String toStatusCode(String taskId, SimulationResult result) {
        String safeTaskId = taskId == null || taskId.isBlank() ? "task" : taskId;
        if (result == null) {
            return "task:simulate:name=" + safeTaskId + ":success=0.00:eta=0";
        }
        return "task:simulate:name=" + safeTaskId
            + ":success=" + String.format(java.util.Locale.ROOT, "%.2f", result.successChance())
            + ":eta=" + result.estimatedTicks();
    }
}
