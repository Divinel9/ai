package dev.aicompanion.mod.gather;

import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

final class TradePriceSnapshotCodec {
    String serialize(Map<String, TradeTaskController.TradePriceRecord> prices) {
        if (prices == null || prices.isEmpty()) {
            return "";
        }
        return new TreeMap<>(prices).entrySet().stream()
            .map(entry -> entry.getKey() + "=" + entry.getValue().cost())
            .collect(Collectors.joining(";"));
    }

    String emitCode(Map<String, TradeTaskController.TradePriceRecord> prices) {
        String snapshot = serialize(prices);
        int count = prices == null ? 0 : prices.size();
        return "trade:price_snapshot:items=" + count + ":data=" + (snapshot.isBlank() ? "none" : snapshot);
    }
}
