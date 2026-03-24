package dev.aicompanion.mod.gather;

import java.util.List;

final class TradeStatsCollector {
    static final int STATS_UPDATE_INTERVAL = 600;
    static final int HISTORY_SIZE = 200;
    static final int TOP_TRADES_COUNT = 10;
    record TradeStats(int totalTrades, int netEmeralds, String bestDeal) {}

    TradeStats summarize(List<TradeProfitReport.TradeRecord> records, int netEmeralds) {
        if (records == null || records.isEmpty()) {
            return new TradeStats(0, netEmeralds, "none");
        }
        TradeProfitReport.TradeRecord best = records.stream()
            .max(java.util.Comparator.comparingInt(record -> record.sellPrice() - record.buyPrice()))
            .orElse(records.getFirst());
        return new TradeStats(records.size(), netEmeralds, best.itemId());
    }

    String emitCode(TradeStats stats) {
        TradeStats normalized = stats == null ? new TradeStats(0, 0, "none") : stats;
        return "trade:stats:total=" + normalized.totalTrades()
            + ":profit=" + normalized.netEmeralds()
            + ":best_deal=" + normalized.bestDeal();
    }
}
