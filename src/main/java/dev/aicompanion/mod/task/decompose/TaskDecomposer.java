package dev.aicompanion.mod.task.decompose;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;
import java.util.Locale;

public final class TaskDecomposer {
    public record SubTask(String name, int order, List<String> dependencies) {
        public SubTask {
            name = name == null ? "" : name;
            dependencies = List.copyOf(dependencies == null ? List.of() : dependencies);
        }
    }

    public List<SubTask> decompose(String taskType) {
        String normalized = taskType == null ? "" : taskType.toLowerCase(Locale.ROOT);
        if ("build_house".equals(normalized)) {
            return List.of(
                new SubTask("clear_site", 1, List.of()),
                new SubTask("build_walls", 2, List.of("clear_site")),
                new SubTask("build_roof", 3, List.of("build_walls")),
                new SubTask("place_door_windows", 4, List.of("build_walls")),
                new SubTask("place_furniture", 5, List.of("build_roof", "place_door_windows"))
            );
        }
        return List.of(new SubTask(normalized.isBlank() ? "task" : normalized, 1, List.of()));
    }

    public boolean isDecomposable(String taskType) {
        return "build_house".equalsIgnoreCase(taskType)
            || "mine_ore".equalsIgnoreCase(taskType)
            || "gather_food".equalsIgnoreCase(taskType);
    }

    public List<CompanionTask> decomposeToTasks(String taskType, long createdAt, String source) {
        return decompose(taskType).stream()
            .map(subTask -> new CompanionTask(
                subTask.name().toUpperCase(Locale.ROOT),
                subTask.name(),
                source == null ? "decomposer" : source,
                new JsonObject(),
                createdAt,
                ""
            ))
            .toList();
    }
}
