package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class TradeStatsVisualization {
    int getTradeVolume(int totalTrades, int days) {
        int safeDays = Math.max(1, days);
        return (int) Math.round((double) Math.max(0, totalTrades) / (double) safeDays);
    }

    String getProfitTrend(List<Integer> recentProfits) {
        if (recentProfits == null || recentProfits.size() < 2) {
            return "stable";
        }
        int first = recentProfits.getFirst();
        int last = recentProfits.getLast();
        if (last > first) {
            return "rising";
        }
        if (last < first) {
            return "falling";
        }
        return "stable";
    }

    List<String> getTopTraded(Map<String, Integer> tradeCounts, int top) {
        if (tradeCounts == null || tradeCounts.isEmpty() || top <= 0) {
            return List.of();
        }
        return tradeCounts.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())
                .thenComparing(Map.Entry.comparingByKey()))
            .limit(top)
            .map(Map.Entry::getKey)
            .toList();
    }

    String emitCode(int volume, String trend) {
        return "trade:viz:volume=" + Math.max(0, volume) + ":trend=" + normalize(trend);
    }

    String emitCode(TradeStatsCollector.TradeStats stats) {
        TradeStatsCollector.TradeStats normalized = stats == null
            ? new TradeStatsCollector.TradeStats(0, 0, "none")
            : stats;
        return "trade:viz:bars=" + normalized.totalTrades()
            + ":profit=" + normalized.netEmeralds()
            + ":focus=" + normalized.bestDeal();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "stable" : value.toLowerCase(Locale.ROOT);
    }
}
