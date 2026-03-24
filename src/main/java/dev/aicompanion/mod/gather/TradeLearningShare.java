package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class TradeLearningShare {
    private final Map<String, Integer> totalPriceByItem = new HashMap<>();
    private final Map<String, Integer> tradeCountByItem = new HashMap<>();
    private int totalTrades;
    private int profitableTrades;

    void recordTrade(String villagerType, String item, int price, boolean wasProfitable) {
        String key = normalize(item);
        totalPriceByItem.merge(key, Math.max(0, price), Integer::sum);
        tradeCountByItem.merge(key, 1, Integer::sum);
        totalTrades += 1;
        if (wasProfitable) {
            profitableTrades += 1;
        }
    }

    double getAveragePrice(String item) {
        String key = normalize(item);
        int trades = tradeCountByItem.getOrDefault(key, 0);
        if (trades <= 0) {
            return 0.0D;
        }
        return (double) totalPriceByItem.getOrDefault(key, 0) / (double) trades;
    }

    String shareKnowledge() {
        int profitableRate = totalTrades <= 0
            ? 0
            : (int) Math.round(((double) profitableTrades / (double) totalTrades) * 100.0D);
        return emitCode(totalTrades, profitableRate);
    }

    String emitCode(int tradesRecorded, int profitableRate) {
        return "trade:learning:trades=" + Math.max(0, tradesRecorded) + ":profitable_rate=" + Math.max(0, profitableRate);
    }

    String emitCode(String itemId, int observations) {
        return "trade:learning:item=" + normalize(itemId) + ":observations=" + Math.max(0, observations);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "item" : value.toLowerCase(Locale.ROOT);
    }
}
