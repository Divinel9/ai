package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Map;

final class ResourceReservationManager {
    static final int MAX_RESERVATIONS = 10;
    static final long RESERVATION_TIMEOUT_TICKS = 6000L;

    private final Map<String, Reservation> reservations = new LinkedHashMap<>();

    boolean reserve(String taskId, Map<String, Integer> requiredResources) {
        if (taskId == null || taskId.isBlank() || requiredResources == null || requiredResources.isEmpty()) {
            return false;
        }
        if (!this.reservations.containsKey(taskId) && this.reservations.size() >= MAX_RESERVATIONS) {
            String oldest = this.reservations.entrySet().stream()
                .min(Map.Entry.comparingByValue((left, right) -> Long.compare(left.createdAt(), right.createdAt())))
                .map(Map.Entry::getKey)
                .orElse("");
            if (!oldest.isBlank()) {
                this.reservations.remove(oldest);
            }
        }
        this.reservations.put(taskId, new Reservation(Map.copyOf(requiredResources), System.currentTimeMillis()));
        return true;
    }

    void release(String taskId) {
        if (taskId != null) {
            this.reservations.remove(taskId);
        }
    }

    Map<String, Integer> totalReserved() {
        Map<String, Integer> totals = new LinkedHashMap<>();
        this.reservations.values().forEach(reservation ->
            reservation.resources().forEach((itemId, count) -> totals.merge(itemId, count, Integer::sum))
        );
        return Map.copyOf(totals);
    }

    String emitCode() {
        int tasks = this.reservations.size();
        int items = totalReserved().values().stream().mapToInt(Integer::intValue).sum();
        return "gather:reserve:tasks=" + tasks + ":items=" + items;
    }

    private record Reservation(Map<String, Integer> resources, long createdAt) {
    }
}
