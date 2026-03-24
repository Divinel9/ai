package dev.aicompanion.mod.gather;

final class TradeEconomicReport {
    static final String REPORT_STATUS_PROFIT = "trade.report.profit";
    static final int MAX_REPORT_ITEMS = 15;

    String generateReport(int balance, int totalTrades, double profitRate) {
        return "trade:economic_report:balance="
            + Math.max(0, balance)
            + ":trades="
            + Math.max(0, totalTrades)
            + ":profit_rate="
            + String.format(java.util.Locale.ROOT, "%.2f", Math.max(0.0D, profitRate))
            + ":channel="
            + REPORT_STATUS_PROFIT;
    }

    String generateReport(int balance, int totalTrades, double profitRate, int goalProgress, int goalTarget) {
        return generateReport(balance, totalTrades, profitRate)
            + ":goal="
            + Math.max(0, goalProgress)
            + "/"
            + Math.max(0, goalTarget)
            + ":items="
            + MAX_REPORT_ITEMS;
    }
}
