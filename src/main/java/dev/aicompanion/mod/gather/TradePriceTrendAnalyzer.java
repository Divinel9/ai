package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;

final class TradePriceTrendAnalyzer {
    static final int MOVING_AVERAGE_WINDOW = 5;
    static final double TREND_UP_THRESHOLD = 0.1D;
    static final double TREND_DOWN_THRESHOLD = -0.1D;
    static final double SPIKE_THRESHOLD = 0.3D;

    enum Trend {
        RISING,
        FALLING,
        STABLE
    }

    String analyzeTrend(String itemType, List<Integer> priceHistory) {
        List<Integer> safeHistory = priceHistory == null ? List.of() : priceHistory.stream().limit(MOVING_AVERAGE_WINDOW * 2).toList();
        Trend trend = analyzeTrendState(safeHistory);
        return "trade:price_trend:item=" + normalize(itemType) + ":trend=" + trend.name().toLowerCase(Locale.ROOT);
    }

    Trend analyzeTrendState(List<Integer> priceHistory) {
        List<Integer> safeHistory = priceHistory == null ? List.of() : priceHistory.stream().limit(MOVING_AVERAGE_WINDOW * 2).toList();
        if (safeHistory.size() < 2) {
            return Trend.STABLE;
        }
        int recentWindow = Math.min(MOVING_AVERAGE_WINDOW, safeHistory.size());
        List<Integer> recent = safeHistory.subList(0, recentWindow);
        List<Integer> previous = safeHistory.subList(Math.max(0, safeHistory.size() - recentWindow), safeHistory.size());
        double previousAverage = movingAverage(previous);
        if (previousAverage <= 0.0D) {
            return Trend.STABLE;
        }
        double recentAverage = movingAverage(recent);
        double delta = (recentAverage - previousAverage) / previousAverage;
        if (delta >= TREND_UP_THRESHOLD) {
            return Trend.RISING;
        }
        if (delta <= TREND_DOWN_THRESHOLD) {
            return Trend.FALLING;
        }
        return Trend.STABLE;
    }

    private double movingAverage(List<Integer> values) {
        return values.stream().mapToInt(Integer::intValue).average().orElse(0.0D);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "item" : value.toLowerCase(Locale.ROOT);
    }
}
