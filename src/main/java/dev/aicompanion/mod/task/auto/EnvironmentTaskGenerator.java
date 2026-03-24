package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.task.scheduler.TaskEntry;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class EnvironmentTaskGenerator {
    private static final long GENERATION_COOLDOWN_TICKS = 400L;
    private static final int MAX_AUTO_TASKS = 5;
    private static final boolean BOUNDARY_CATCH_ENABLED = true;
    private static final String DEFAULT_TASK_ON_ERROR = "idle";
    private static final boolean ERROR_PROPAGATION_BLOCK = true;

    public List<TaskEntry> generate(List<String> observations, Set<String> activeTaskIds) {
        try {
            if (observations == null || observations.isEmpty()) {
                return List.of();
            }
            List<TaskEntry> generated = new ArrayList<>();
            for (String observation : observations) {
                String taskType = mapObservationToTask(observation);
                if (taskType.isBlank() || isDuplicate(taskType, activeTaskIds) || generated.stream().anyMatch(entry -> entry.id().equals(taskType))) {
                    continue;
                }
                int priority = priority(taskType);
                generated.add(new TaskEntry(taskType, priority, estimateTicks(taskType), Map.of("createdTick", "0", "source", sanitize(observation))));
                if (generated.size() >= MAX_AUTO_TASKS) {
                    break;
                }
            }
            return List.copyOf(generated);
        } catch (RuntimeException exception) {
            if (!BOUNDARY_CATCH_ENABLED || !ERROR_PROPAGATION_BLOCK) {
                throw exception;
            }
            return List.of(defaultTaskEntry("observation_error"));
        }
    }

    public String mapObservationToTask(String observation) {
        String normalized = observation == null ? "" : observation.trim().toLowerCase(Locale.ROOT);
        if (normalized.contains("enemy") || normalized.contains("hostile") || normalized.contains("threat")) {
            return "combat";
        }
        if (normalized.contains("ore") || normalized.contains("resource")) {
            return "mine";
        }
        if (normalized.contains("villager") || normalized.contains("trade")) {
            return "trade";
        }
        if (normalized.contains("crop") || normalized.contains("harvest")) {
            return "farm";
        }
        if (normalized.contains("fire") || normalized.contains("lava")) {
            return "respond_hazard";
        }
        if (normalized.contains("shelter") || normalized.contains("night")) {
            return "seek_shelter";
        }
        return "";
    }

    public boolean isDuplicate(String taskType, Set<String> activeIds) {
        return taskType == null || taskType.isBlank() || (activeIds != null && activeIds.contains(taskType));
    }

    private static int priority(String taskType) {
        return switch (taskType) {
            case "combat", "respond_hazard", "seek_shelter" -> 3;
            case "mine", "trade", "farm" -> 2;
            default -> 1;
        };
    }

    private static long estimateTicks(String taskType) {
        return switch (taskType) {
            case "combat" -> 120L;
            case "respond_hazard", "seek_shelter" -> 80L;
            case "trade" -> 180L;
            case "farm" -> 200L;
            case "mine" -> 240L;
            default -> GENERATION_COOLDOWN_TICKS;
        };
    }

    private static String sanitize(String observation) {
        if (observation == null || observation.isBlank()) {
            return "unknown";
        }
        return observation.toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    private static TaskEntry defaultTaskEntry(String source) {
        return new TaskEntry(DEFAULT_TASK_ON_ERROR, 1, GENERATION_COOLDOWN_TICKS, Map.of("createdTick", "0", "source", source));
    }
}
