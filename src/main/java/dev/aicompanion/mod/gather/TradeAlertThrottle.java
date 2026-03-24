package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Map;

final class TradeAlertThrottle {
    static final long DEFAULT_INTERVAL = 200L;

    private final Map<String, Long> lastAlertByKey = new HashMap<>();

    boolean shouldEmit(String key, long tick, long interval) {
        String normalized = normalize(key);
        long lastTick = this.lastAlertByKey.getOrDefault(normalized, Long.MIN_VALUE);
        if (lastTick != Long.MIN_VALUE && tick - lastTick < Math.max(0L, interval)) {
            return false;
        }
        this.lastAlertByKey.put(normalized, tick);
        return true;
    }

    String emitCode(String key, long interval) {
        return "trade:alert_throttle:key=" + normalize(key) + ":interval=" + Math.max(0L, interval);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "trade" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
