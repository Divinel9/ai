package dev.aicompanion.mod.task.multitask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TaskEventBus {
    public static final int EVENT_BUS_MAX_SUBSCRIBERS = 20;
    private final Map<String, List<String>> subscriptions = new HashMap<>();
    private final TaskCommunicationChannel channel = new TaskCommunicationChannel();

    public void publish(String eventType, String data) {
        if (eventType == null || eventType.isBlank()) {
            return;
        }
        for (String taskId : this.subscriptions.getOrDefault(eventType, List.of())) {
            this.channel.send("event_bus", taskId, (data == null ? "" : data));
        }
    }

    public void subscribe(String eventType, String taskId) {
        if (eventType == null || eventType.isBlank() || taskId == null || taskId.isBlank()) {
            return;
        }
        List<String> subscribers = this.subscriptions.computeIfAbsent(eventType, ignored -> new ArrayList<>());
        if (!subscribers.contains(taskId) && subscribers.size() < EVENT_BUS_MAX_SUBSCRIBERS) {
            subscribers.add(taskId);
        }
    }

    public TaskCommunicationChannel channel() {
        return this.channel;
    }
}
