package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

final class TradeValueHoldList {
    static final int HOLD_LIST_MAX = 30;

    private final Map<String, Integer> holdList = new LinkedHashMap<>();

    void addToHoldList(String itemType, int minQuantity) {
        if (this.holdList.size() >= HOLD_LIST_MAX && !this.holdList.containsKey(normalize(itemType))) {
            return;
        }
        this.holdList.put(normalize(itemType), Math.max(0, minQuantity));
    }

    boolean isOnHoldList(String itemType) {
        return this.holdList.containsKey(normalize(itemType));
    }

    String emitCode(String itemType) {
        String normalized = normalize(itemType);
        return "trade:hold:item=" + normalized + ":min=" + this.holdList.getOrDefault(normalized, 0);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "item" : value.toLowerCase(Locale.ROOT);
    }
}
