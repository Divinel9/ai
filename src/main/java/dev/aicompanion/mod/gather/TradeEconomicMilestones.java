package dev.aicompanion.mod.gather;

import java.util.Map;

final class TradeEconomicMilestones {
    static final int MILESTONE_FIRST_TRADE = 1;

    boolean checkMilestone(String milestoneId, Map<String, Integer> stats) {
        Map<String, Integer> safeStats = stats == null ? Map.of() : stats;
        String normalized = normalize(milestoneId);
        if ("first_trade".equals(normalized)) {
            return safeStats.getOrDefault("trades", 0) >= MILESTONE_FIRST_TRADE;
        }
        if ("profit_100".equals(normalized)) {
            return safeStats.getOrDefault("profit", 0) >= 100;
        }
        return false;
    }

    String emitCode(String milestoneId, boolean completed) {
        return "trade:milestone:id=" + normalize(milestoneId) + ":completed=" + completed;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
