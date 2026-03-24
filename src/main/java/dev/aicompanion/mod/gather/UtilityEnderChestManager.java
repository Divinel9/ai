package dev.aicompanion.mod.gather;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class UtilityEnderChestManager {
    static final int ENDER_CHEST_SLOTS = 27;

    private final Set<String> priorityItems = new LinkedHashSet<>();

    void setPriorityItems(List<String> items) {
        this.priorityItems.clear();
        if (items == null) {
            return;
        }
        items.stream().limit(ENDER_CHEST_SLOTS).map(this::normalize).forEach(this.priorityItems::add);
    }

    boolean shouldStoreInEnderChest(String itemType) {
        return this.priorityItems.contains(normalize(itemType));
    }

    boolean shouldStore(String itemType, int value) {
        return shouldStoreInEnderChest(itemType) || Math.max(0, value) >= 16;
    }

    List<String> getStoredItems(java.util.Map<String, Integer> enderInventory) {
        if (enderInventory == null || enderInventory.isEmpty()) {
            return List.of();
        }
        return enderInventory.entrySet().stream()
            .filter(entry -> entry.getValue() != null && entry.getValue() > 0)
            .map(java.util.Map.Entry::getKey)
            .map(this::normalize)
            .sorted()
            .toList();
    }

    int getCapacity(int usedSlots) {
        return Math.max(0, ENDER_CHEST_SLOTS - Math.max(0, usedSlots));
    }

    String emitCode(int stored, int capacity) {
        return "utility:ender_chest:stored=" + Math.max(0, stored) + ":capacity=" + Math.max(0, capacity);
    }

    String emitCode(int stored, int capacity, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:ender_chest:stored=" + Math.max(0, stored)
            + ":capacity=" + Math.max(0, capacity)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + chestMode(normalizedContext)
            + ":focus=" + chestFocus(normalizedContext);
    }

    String emitCode(String itemId, int count) {
        return "utility:ender_chest:stored=" + normalize(itemId) + ":count=" + Math.max(0, count);
    }

    String emitCode(String itemId, int count, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:ender_chest:stored=" + normalize(itemId)
            + ":count=" + Math.max(0, count)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + chestMode(normalizedContext)
            + ":focus=" + chestFocus(normalizedContext);
    }

    String emitPriorityCode(String itemId) {
        return "utility:ender_priority:item=" + normalize(itemId) + ":store=" + shouldStoreInEnderChest(itemId);
    }

    private String chestMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "secure";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "restock";
        }
        return "store";
    }

    private String chestFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "resources";
        }
        return "storage";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "item" : value.toLowerCase(Locale.ROOT);
    }
}
