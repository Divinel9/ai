package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class TradeSupplyDemandTracker {
    static final int DEMAND_CHECK_INTERVAL = 200;
    static final double HIGH_DEMAND_PENALTY = 0.2D;
    static final double LOW_DEMAND_BONUS = 0.1D;
    static final int SUPPLY_DEMAND_HISTORY = 50;

    private final Map<String, Integer> supplyByItem = new HashMap<>();
    private final Map<String, Integer> demandByItem = new HashMap<>();

    void trackSupply(String itemType, int available) {
        supplyByItem.put(normalize(itemType), clamp(available));
    }

    void trackDemand(String itemType, int needed) {
        demandByItem.put(normalize(itemType), clamp(needed));
    }

    int getSupply(String itemType) {
        return supplyByItem.getOrDefault(normalize(itemType), 0);
    }

    int getDemand(String itemType) {
        return demandByItem.getOrDefault(normalize(itemType), 0);
    }

    String emitCode(String itemType) {
        String normalized = normalize(itemType);
        return "trade:supply_demand:item=" + normalized
            + ":supply=" + getSupply(normalized)
            + ":demand=" + getDemand(normalized);
    }

    double priceModifier(String itemType) {
        int supply = getSupply(itemType);
        int demand = getDemand(itemType);
        if (demand > supply) {
            return 1.0D + HIGH_DEMAND_PENALTY;
        }
        if (supply > demand * 2) {
            return 1.0D - LOW_DEMAND_BONUS;
        }
        return 1.0D;
    }

    private int clamp(int value) {
        return Math.max(0, Math.min(SUPPLY_DEMAND_HISTORY * 10, value));
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "item" : value.toLowerCase(Locale.ROOT);
    }
}
