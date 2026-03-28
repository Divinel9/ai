package dev.aicompanion.mod.gather;

import java.util.List;

final class MarketAnalyzer {
    static final double TREND_THRESHOLD = 0.1D;

    enum Trend { RISING, STABLE, FALLING }
    record PricePoint(int price, long tick) {}

    Trend analyzeTrend(String itemId, List<PricePoint> history) {
        double changeRate = calculateChangeRate(history);
        if (changeRate >= TREND_THRESHOLD) {
            return Trend.RISING;
        }
        if (changeRate <= -TREND_THRESHOLD) {
            return Trend.FALLING;
        }
        return Trend.STABLE;
    }

    double calculateChangeRate(List<PricePoint> points) {
        if (points == null || points.size() < 2 || points.getFirst() == null || points.getLast() == null) {
            return 0.0D;
        }
        int first = points.getFirst().price();
        int last = points.getLast().price();
        if (first <= 0) {
            return 0.0D;
        }
        return (last - first) / (double) first;
    }

    String trendStatusCode(String itemId, Trend trend) {
        return "trade:trend:item=" + normalize(itemId) + ":value=" + trend.name().toLowerCase(java.util.Locale.ROOT);
    }

    private String normalize(String itemId) {
        return itemId == null || itemId.isBlank() ? "item" : itemId;
    }
}
