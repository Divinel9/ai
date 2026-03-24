package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class TradeEfficiencyLearner {
    public static final int TRADE_HISTORY_SIZE = 50;
    public static final double PROFIT_SMOOTHING_FACTOR = 0.2D;
    public static final int PRICE_PATTERN_MIN_SAMPLES = 10;
    private final Map<String, Double> profits = new HashMap<>();
    private final Map<String, Integer> trades = new HashMap<>();
    private final Map<String, Double> smoothedProfit = new HashMap<>();

    public void record(String traderId, double profit) {
        String normalizedTrader = normalize(traderId);
        if (normalizedTrader.isBlank()) {
            return;
        }
        this.profits.merge(normalizedTrader, profit, Double::sum);
        this.trades.merge(normalizedTrader, 1, Integer::sum);
        double currentSmoothed = this.smoothedProfit.getOrDefault(normalizedTrader, profit);
        this.smoothedProfit.put(normalizedTrader, (profit * PROFIT_SMOOTHING_FACTOR) + (currentSmoothed * (1.0D - PROFIT_SMOOTHING_FACTOR)));
    }

    public String getPreferredTrader() {
        return this.smoothedProfit.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("");
    }

    public double getAverageProfit(String traderId) {
        String normalizedTrader = normalize(traderId);
        int count = this.trades.getOrDefault(normalizedTrader, 0);
        if (count <= 0) {
            return 0.0D;
        }
        return this.profits.getOrDefault(normalizedTrader, 0.0D) / count;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
