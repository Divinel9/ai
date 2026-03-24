package dev.aicompanion.mod.gather;

final class TradePiglinBartering {
    static final double GOLD_INGOT_THROW_RANGE = 8.0D;
    static final int BARTER_WAIT_TICKS = 120;
    static final double SAFE_DISTANCE = 6.0D;
    static final double EXPECTED_VALUE_PER_GOLD = 0.7D;
    static final int GOLD_INGOT_BARTER_COUNT = 1;

    int evaluateBarteringValue(String goldItemType, int quantity) {
        String normalized = normalize(goldItemType);
        int normalizedQuantity = Math.max(0, quantity);
        if (!"gold_ingot".equals(normalized)) {
            return 0;
        }
        return normalizedQuantity * 3;
    }

    double expectedReturn(int goldIngots) {
        return Math.max(0, goldIngots) * EXPECTED_VALUE_PER_GOLD;
    }

    boolean isSafeTradeSpot(double hostileDistance) {
        return hostileDistance >= SAFE_DISTANCE;
    }

    String emitCode(String goldItemType, int value) {
        return "trade:piglin_barter:item=" + normalize(goldItemType) + ":value=" + Math.max(0, value);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "gold_ingot" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
