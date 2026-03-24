package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;

final class TradeEconomyDashboard {
    static final String DASHBOARD_STATUS = "trade.dashboard.ok";

    String generateDashboard(int balance, int totalTrades, List<String> topItems) {
        List<String> safeItems = topItems == null ? List.of() : topItems;
        String top = safeItems.isEmpty() ? "none" : normalize(safeItems.getFirst());
        return "trade:dashboard:balance="
            + Math.max(0, balance)
            + ":trades="
            + Math.max(0, totalTrades)
            + ":top="
            + top
            + ":status="
            + DASHBOARD_STATUS;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "none" : value.toLowerCase(Locale.ROOT);
    }
}
