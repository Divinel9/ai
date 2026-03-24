package dev.aicompanion.mod.task.multitask;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AttentionAllocator {
    public static final float TOTAL_ATTENTION_CAPACITY = 1.0f;

    public Map<String, Float> allocateAttention(List<CompanionTask> tasks, float totalCapacity) {
        if (tasks == null || tasks.isEmpty()) {
            return Map.of();
        }
        float safeCapacity = totalCapacity <= 0.0f ? TOTAL_ATTENTION_CAPACITY : totalCapacity;
        int count = 0;
        for (CompanionTask task : tasks) {
            if (task != null) {
                count++;
            }
        }
        if (count == 0) {
            return Map.of();
        }
        float share = safeCapacity / count;
        Map<String, Float> allocations = new LinkedHashMap<>();
        for (CompanionTask task : tasks) {
            if (task != null) {
                allocations.put(task.id(), share);
            }
        }
        return Map.copyOf(allocations);
    }
}
