package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Map;

final class TradeRestockPredictor {
    static final long RESTOCK_INTERVAL_TICKS = 24000L;
    static final double WORKSTATION_CHECK_RANGE = 3.0D;
    static final double RESTOCK_PREDICTION_ACCURACY = 0.8D;
    static final long VISIT_BUFFER_TICKS = 200L;

    private final TradeCalendar tradeCalendar = new TradeCalendar();

    private final Map<String, Long> predictedTickByMerchant = new HashMap<>();

    void record(String merchantId, long currentTick) {
        this.predictedTickByMerchant.put(normalize(merchantId), currentTick + TradeCooldownTracker.DEFAULT_TRADE_COOLDOWN);
    }

    long predictRestock(String merchantId, long currentTick) {
        return Math.max(0L, this.predictedTickByMerchant.getOrDefault(normalize(merchantId), currentTick) - currentTick);
    }

    long predictRestock(String villagerId, long lastTradeTick, long currentTick) {
        long targetTick = Math.max(0L, lastTradeTick) + RESTOCK_INTERVAL_TICKS;
        this.predictedTickByMerchant.put(normalize(villagerId), targetTick);
        return Math.max(0L, targetTick - Math.max(0L, currentTick));
    }

    String emitCode(String merchantId, long currentTick) {
        return "trade:restock:merchant=" + normalize(merchantId) + ":eta=" + predictRestock(merchantId, currentTick);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
