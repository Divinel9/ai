package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.PriorityQueue;

final class ResourcePriorityQueue {
    static final int PRIORITY_URGENT = 0;
    static final int PRIORITY_HIGH = 1;
    static final int PRIORITY_NORMAL = 5;
    static final int MAX_QUEUE_SIZE = 50;

    private final PriorityQueue<ResourceRequest> queue = new PriorityQueue<>(
        Comparator.comparingInt(ResourceRequest::priority)
            .thenComparing(ResourceRequest::taskId)
            .thenComparing(ResourceRequest::itemType)
    );

    boolean enqueueResource(String itemType, int quantity, String taskId, int priority) {
        if (itemType == null || itemType.isBlank() || quantity <= 0 || taskId == null || taskId.isBlank()) {
            return false;
        }
        if (this.queue.size() >= MAX_QUEUE_SIZE) {
            ResourceRequest lowest = this.queue.stream()
                .max(Comparator.comparingInt(ResourceRequest::priority))
                .orElse(null);
            if (lowest == null || priority >= lowest.priority()) {
                return false;
            }
            this.queue.remove(lowest);
        }
        return this.queue.offer(new ResourceRequest(normalize(itemType), quantity, normalize(taskId), Math.max(PRIORITY_URGENT, priority)));
    }

    List<ResourceRequest> snapshot() {
        return this.queue.stream()
            .sorted(Comparator.comparingInt(ResourceRequest::priority).thenComparing(ResourceRequest::taskId).thenComparing(ResourceRequest::itemType))
            .toList();
    }

    String nextStatusCode() {
        ResourceRequest next = this.queue.peek();
        if (next == null) {
            return "";
        }
        return "gather:resource_queue:item=" + next.itemType() + ":count=" + next.quantity() + ":task=" + next.taskId() + ":priority=" + next.priority();
    }

    List<String> queuedItemTypes() {
        List<String> queued = new ArrayList<>();
        snapshot().forEach(request -> queued.add(request.itemType()));
        return List.copyOf(queued);
    }

    record ResourceRequest(String itemType, int quantity, String taskId, int priority) {
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
