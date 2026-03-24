package dev.aicompanion.mod.gather;

final class TradeSystemHealthCheck {
    static final long STALE_TRADE_AGE_TICKS = 24000L;

    String check(int totalTrades, int failedTrades, int villagerCount, long lastTradeAge) {
        int score = getHealthScore(failedTrades, totalTrades);
        if (villagerCount <= 0) {
            score = Math.max(0, score - 40);
        }
        if (lastTradeAge > STALE_TRADE_AGE_TICKS) {
            score = Math.max(0, score - 20);
        }
        return emitCode(score, getRecommendation(score));
    }

    int getHealthScore(int failed, int total) {
        if (total <= 0) {
            return failed > 0 ? 0 : 100;
        }
        double successRate = 1.0D - ((double) Math.max(0, failed) / (double) total);
        return (int) Math.max(0L, Math.min(100L, Math.round(successRate * 100.0D)));
    }

    String getRecommendation(int score) {
        if (score < 40) {
            return "pause_and_restock";
        }
        if (score < 70) {
            return "reduce_risk";
        }
        return "maintain";
    }

    String emitCode(int score, String recommendation) {
        return "trade:health:score=" + Math.max(0, score) + ":recommendation=" + normalize(recommendation);
    }

    String assess(double reliability, int visibleOffers, int balance) {
        if (visibleOffers <= 0) {
            return "trade:health:state=degraded:reason=no_offers";
        }
        if (reliability < 0.4D) {
            return "trade:health:state=degraded:reason=low_reliability";
        }
        if (balance < 0) {
            return "trade:health:state=degraded:reason=debt";
        }
        return "trade:health:state=healthy:reason=stable";
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "maintain" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
