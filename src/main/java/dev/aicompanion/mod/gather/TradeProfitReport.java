package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;

final class TradeProfitReport {
    record TradeRecord(String itemId, int buyPrice, int sellPrice, long tick) {}
    record ProfitReport(int totalProfit, double roi, int tradeCount, double profitPerTrade) {}

    ProfitReport generateReport(List<TradeRecord> log, long periodTicks) {
        if (log == null || log.isEmpty()) {
            return new ProfitReport(0, 0.0D, 0, 0.0D);
        }
        int investment = 0;
        int profit = 0;
        for (TradeRecord record : log) {
            investment += Math.max(0, record.buyPrice());
            profit += Math.max(0, record.sellPrice()) - Math.max(0, record.buyPrice());
        }
        double roi = investment <= 0 ? 0.0D : profit / (double) investment;
        double profitPerTrade = log.isEmpty() ? 0.0D : profit / (double) log.size();
        return new ProfitReport(profit, roi, log.size(), profitPerTrade);
    }

    String toStatusCode(ProfitReport report) {
        if (report == null) {
            return "trade:report:profit=0:roi=0.00:trades=0";
        }
        return "trade:report:profit="
            + report.totalProfit()
            + ":roi="
            + String.format(Locale.ROOT, "%.2f", report.roi())
            + ":trades="
            + report.tradeCount();
    }
}
