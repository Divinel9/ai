package dev.aicompanion.mod.task;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class TaskSurfaceSupport {
    private TaskSurfaceSupport() {
    }

    static List<CompanionTask> safeTasks(List<CompanionTask> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return List.of();
        }
        return tasks.stream().filter(task -> task != null).toList();
    }

    static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    static String actionKey(CompanionTask task) {
        if (task == null) {
            return "idle";
        }
        return normalize(task.actionId()).replace(' ', '_');
    }

    static String domain(CompanionTask task) {
        String joined = actionKey(task) + ":" + normalize(task == null ? "" : task.goal());
        if (joined.contains("combat") || joined.contains("attack") || joined.contains("fight")) {
            return "combat";
        }
        if (joined.contains("build") || joined.contains("repair") || joined.contains("place")) {
            return "build";
        }
        if (joined.contains("farm") || joined.contains("harvest") || joined.contains("crop")) {
            return "farm";
        }
        if (joined.contains("gather") || joined.contains("collect") || joined.contains("mine") || joined.contains("dig")) {
            return "gather";
        }
        if (joined.contains("explore") || joined.contains("scout") || joined.contains("travel")) {
            return "explore";
        }
        if (joined.contains("inventory") || joined.contains("store") || joined.contains("craft")) {
            return "utility";
        }
        return "general";
    }

    static int priorityWeight(TaskPriority priority) {
        return switch (priority == null ? TaskPriority.NORMAL : priority) {
            case CRITICAL -> 100;
            case HIGH -> 80;
            case NORMAL -> 60;
            case LOW -> 40;
        };
    }

    static JsonObject params(CompanionTask task) {
        return task == null ? new JsonObject() : task.params();
    }

    static String stringValue(JsonObject params, String key) {
        if (params == null || key == null || key.isBlank() || !params.has(key)) {
            return "";
        }
        JsonElement element = params.get(key);
        if (element == null || element.isJsonNull()) {
            return "";
        }
        if (element.isJsonPrimitive()) {
            return normalize(element.getAsString());
        }
        return "";
    }

    static int intValue(JsonObject params, String key) {
        if (params == null || key == null || key.isBlank() || !params.has(key)) {
            return 0;
        }
        JsonElement element = params.get(key);
        if (element == null || element.isJsonNull() || !element.isJsonPrimitive()) {
            return 0;
        }
        try {
            return Math.max(0, element.getAsInt());
        } catch (RuntimeException exception) {
            return 0;
        }
    }

    static List<String> stringList(JsonObject params, String key) {
        if (params == null || key == null || key.isBlank() || !params.has(key)) {
            return List.of();
        }
        JsonElement element = params.get(key);
        if (element == null || element.isJsonNull()) {
            return List.of();
        }
        if (element.isJsonPrimitive()) {
            String value = normalize(element.getAsString());
            return value.isBlank() ? List.of() : List.of(value);
        }
        if (!element.isJsonArray()) {
            return List.of();
        }
        JsonArray array = element.getAsJsonArray();
        List<String> values = new ArrayList<>();
        for (JsonElement entry : array) {
            if (entry != null && entry.isJsonPrimitive()) {
                String value = normalize(entry.getAsString());
                if (!value.isBlank()) {
                    values.add(value);
                }
            }
        }
        return List.copyOf(values);
    }

    static String primaryTarget(CompanionTask task) {
        JsonObject params = params(task);
        for (String key : List.of("target", "resource", "structure", "destination", "mob", "item")) {
            String value = stringValue(params, key);
            if (!value.isBlank()) {
                return value;
            }
        }
        return domain(task);
    }

    static int requestedAmount(CompanionTask task) {
        JsonObject params = params(task);
        for (String key : List.of("amount", "count", "quantity", "required")) {
            int value = intValue(params, key);
            if (value > 0) {
                return value;
            }
        }
        return 1;
    }

    static List<String> dependencies(CompanionTask task) {
        JsonObject params = params(task);
        List<String> values = new ArrayList<>();
        values.addAll(stringList(params, "depends_on"));
        values.addAll(stringList(params, "requires"));
        String prerequisite = stringValue(params, "prerequisite");
        if (!prerequisite.isBlank()) {
            values.add(prerequisite);
        }
        return values.stream().distinct().toList();
    }

    static String conflictKey(CompanionTask task) {
        return domain(task) + ":" + primaryTarget(task) + ":" + normalize(task == null ? "" : task.timeCondition());
    }

    public static CompanionTask createAutoTask(
        String actionId,
        String goal,
        String source,
        JsonObject params,
        long currentTick,
        TaskPriority priority
    ) {
        CompanionTask task = new CompanionTask(actionId, goal, source, params, Math.max(0L, currentTick), "auto");
        task.setPriority(priority);
        task.setMaxRetries(1);
        return task;
    }

    static String compactTaskLabel(CompanionTask task) {
        if (task == null) {
            return "task:none";
        }
        return actionKey(task) + ":" + primaryTarget(task);
    }
}
