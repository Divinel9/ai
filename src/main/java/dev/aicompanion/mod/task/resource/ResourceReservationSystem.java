package dev.aicompanion.mod.task.resource;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class ResourceReservationSystem {
    public static final long RESERVATION_TIMEOUT_TICKS = 6000L;

    private final Map<String, Reservation> reservationsByResource = new HashMap<>();
    private final Map<String, Set<String>> resourcesByTask = new HashMap<>();

    public boolean reserve(String taskId, String resourceType, int amount) {
        if (taskId == null || taskId.isBlank() || resourceType == null || resourceType.isBlank() || amount <= 0) {
            return false;
        }
        Reservation existing = this.reservationsByResource.get(resourceType);
        if (existing != null && !existing.taskId().equals(taskId)) {
            return false;
        }
        this.reservationsByResource.put(resourceType, new Reservation(taskId, resourceType, amount));
        this.resourcesByTask.computeIfAbsent(taskId, ignored -> new HashSet<>()).add(resourceType);
        return true;
    }

    public void release(String taskId) {
        if (taskId == null || taskId.isBlank()) {
            return;
        }
        Set<String> resources = this.resourcesByTask.remove(taskId);
        if (resources == null) {
            return;
        }
        for (String resource : resources) {
            Reservation reservation = this.reservationsByResource.get(resource);
            if (reservation != null && taskId.equals(reservation.taskId())) {
                this.reservationsByResource.remove(resource);
            }
        }
    }

    public record Reservation(String taskId, String resourceType, int amount) {
        public Reservation {
            taskId = taskId == null || taskId.isBlank() ? "task" : taskId;
            resourceType = resourceType == null || resourceType.isBlank() ? "resource" : resourceType;
            amount = Math.max(0, amount);
        }
    }
}
