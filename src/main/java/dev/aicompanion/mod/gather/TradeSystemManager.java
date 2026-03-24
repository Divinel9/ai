package dev.aicompanion.mod.gather;

import java.util.Locale;

final class TradeSystemManager {
    String getSystemStatus(int activeTrades, int pendingTrades, int failedTrades) {
        if (failedTrades > activeTrades + pendingTrades) {
            return "paused";
        }
        if (failedTrades > 0 || pendingTrades > activeTrades) {
            return "degraded";
        }
        return "healthy";
    }

    int getEfficiency(int completed, int attempted) {
        if (attempted <= 0) {
            return 0;
        }
        return (int) Math.round(((double) Math.max(0, completed) / (double) attempted) * 100.0D);
    }

    boolean shouldPauseTrades(int failureRate) {
        return failureRate > 50;
    }

    String emitCode(String status, int efficiency) {
        return "trade:system:status=" + normalize(status) + ":efficiency=" + Math.max(0, efficiency);
    }

    String emitCode(String decisionAction, String healthState, int activeMerchants) {
        return "trade:system:decision=" + normalize(decisionAction)
            + ":health=" + normalize(healthState)
            + ":merchants=" + Math.max(0, activeMerchants);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }
}
