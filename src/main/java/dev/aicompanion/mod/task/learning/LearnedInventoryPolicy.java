package dev.aicompanion.mod.task.learning;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class LearnedInventoryPolicy {
    private final Map<String, int[]> itemUsefulness = new HashMap<>();

    public boolean shouldKeep(String itemId, Set<String> frequentItems) {
        return (frequentItems != null && frequentItems.contains(itemId)) || shouldKeep(itemId);
    }

    public void recordItemValue(String item, boolean wasUseful) {
        if (item == null || item.isBlank()) {
            return;
        }
        int[] stats = this.itemUsefulness.computeIfAbsent(item, ignored -> new int[2]);
        stats[0]++;
        if (wasUseful) {
            stats[1]++;
        }
    }

    public boolean shouldKeep(String item) {
        int[] stats = this.itemUsefulness.get(item);
        if (stats == null || stats[0] <= 0) {
            return false;
        }
        return stats[1] / (double) stats[0] >= 0.5D;
    }

    public List<String> getDropPriority(List<String> items) {
        if (items == null || items.isEmpty()) {
            return List.of();
        }
        List<String> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparingDouble(this::usefulnessScore));
        return List.copyOf(sorted);
    }

    private double usefulnessScore(String item) {
        int[] stats = this.itemUsefulness.get(item);
        if (stats == null || stats[0] <= 0) {
            return 0.0D;
        }
        return stats[1] / (double) stats[0];
    }
}
