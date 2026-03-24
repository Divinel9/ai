package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Map;

final class TradeInventoryTracker {
    static final boolean RESERVE_ENABLED = true;
    static final int INVENTORY_SCAN_INTERVAL = 100;
    static final int MAX_RESERVED_TYPES = 10;
    static final int INVENTORY_PREP_SLOTS = 9;

    record InventoryPrepPlan(String targetTrade, int quantity, int slotsNeeded) {}

    private final Map<String, Boolean> availability = new HashMap<>();
    private final Map<String, Integer> reservedByItem = new HashMap<>();

    void record(String merchantId, String item, boolean available) {
        this.availability.put(key(merchantId, item), available);
    }

    boolean isAvailable(String merchantId, String item) {
        return this.availability.getOrDefault(key(merchantId, item), true);
    }

    void reserve(String itemType, int quantity) {
        if (!RESERVE_ENABLED || itemType == null || itemType.isBlank()) {
            return;
        }
        if (this.reservedByItem.size() >= MAX_RESERVED_TYPES && !this.reservedByItem.containsKey(normalize(itemType))) {
            return;
        }
        this.reservedByItem.put(normalize(itemType), Math.max(0, quantity));
    }

    int remaining(String itemType, int currentAmount) {
        return Math.max(0, Math.max(0, currentAmount) - this.reservedByItem.getOrDefault(normalize(itemType), 0));
    }

    InventoryPrepPlan prepareInventory(String targetTrade, int quantity) {
        int normalizedQuantity = Math.max(0, quantity);
        int slotsNeeded = normalizedQuantity == 0 ? 0 : (int) Math.ceil(normalizedQuantity / 64.0D);
        return new InventoryPrepPlan(normalize(targetTrade), normalizedQuantity, Math.min(INVENTORY_PREP_SLOTS, slotsNeeded));
    }

    String emitCode(String merchantId, String item) {
        return "trade:stock:merchant=" + normalize(merchantId)
            + ":item=" + normalize(item)
            + ":available=" + isAvailable(merchantId, item)
            + ":reserved=" + this.reservedByItem.getOrDefault(normalize(item), 0);
    }

    String emitPrepCode(InventoryPrepPlan plan) {
        InventoryPrepPlan safePlan = plan == null ? new InventoryPrepPlan("trade", 0, 0) : plan;
        return "trade:inventory_prep:target=" + safePlan.targetTrade()
            + ":quantity=" + safePlan.quantity()
            + ":slots=" + safePlan.slotsNeeded();
    }

    private String key(String merchantId, String item) {
        return normalize(merchantId) + "|" + normalize(item);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
