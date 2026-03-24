package dev.aicompanion.mod.task.event;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TaskEventBus {
    private final Map<String, List<TaskEventListener>> listeners = new LinkedHashMap<>();

    public void subscribe(String eventType, TaskEventListener listener) {
        if (eventType == null || eventType.isBlank() || listener == null) {
            return;
        }
        this.listeners.computeIfAbsent(eventType, ignored -> new ArrayList<>()).add(listener);
    }

    public void publish(String eventType, TaskEvent event) {
        if (eventType == null || eventType.isBlank() || event == null) {
            return;
        }
        for (TaskEventListener listener : this.listeners.getOrDefault(eventType, List.of())) {
            listener.onEvent(event);
        }
    }

    public record TaskEvent(String taskId, String detail, long tick) {
    }

    @FunctionalInterface
    public interface TaskEventListener {
        void onEvent(TaskEvent event);
    }
}
