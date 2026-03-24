package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;

final class TradeEconomicNotifier {
    static final String NOTIFY_LOW_BALANCE = "trade.notify.low_balance";

    String generateNotification(String eventType, Map<String, Object> data) {
        Map<String, Object> safeData = data == null ? Map.of() : data;
        String normalizedEvent = normalize(eventType);
        Object value = safeData.getOrDefault("value", safeData.getOrDefault("balance", 0));
        return "trade:econ_notify:event=" + normalizedEvent + ":value=" + value + ":channel=" + normalize(channelFor(normalizedEvent));
    }

    private String channelFor(String eventType) {
        if ("low_balance".equals(eventType)) {
            return NOTIFY_LOW_BALANCE;
        }
        return "trade.notify.generic";
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }
}
