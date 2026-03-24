package dev.aicompanion.mod.task.parallel;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class ParallelSlotManager {
    public static final int MAX_PARALLEL_SLOTS = 3;
    private static final double SLOT_RESOURCE_LIMIT = 0.6D;

    private final Map<Integer, String> slotAssignments = new HashMap<>();
    private final Map<Integer, Double> slotLoad = new HashMap<>();

    public boolean assignSlot(CompanionTask task, int slotId) {
        if (task == null || slotId < 0 || slotId >= MAX_PARALLEL_SLOTS || this.slotAssignments.containsKey(slotId)) {
            return false;
        }
        this.slotAssignments.put(slotId, task.id());
        this.slotLoad.put(slotId, estimateLoad(task));
        return true;
    }

    public void releaseSlot(int slotId) {
        this.slotAssignments.remove(slotId);
        this.slotLoad.remove(slotId);
    }

    public Optional<String> taskAt(int slotId) {
        return Optional.ofNullable(this.slotAssignments.get(slotId));
    }

    public Optional<Integer> findAvailableSlot(CompanionTask task) {
        double load = estimateLoad(task);
        for (int slot = 0; slot < MAX_PARALLEL_SLOTS; slot++) {
            if (!this.slotAssignments.containsKey(slot) && load <= SLOT_RESOURCE_LIMIT) {
                return Optional.of(slot);
            }
        }
        return Optional.empty();
    }

    private double estimateLoad(CompanionTask task) {
        if (task == null) {
            return 0.0D;
        }
        return switch (task.priority()) {
            case CRITICAL -> 0.6D;
            case HIGH -> 0.45D;
            case NORMAL -> 0.3D;
            case LOW -> 0.2D;
        };
    }
}
