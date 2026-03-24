package dev.aicompanion.mod.gather;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class TradeMarketPriceMemory {
    static final int PRICE_HISTORY_MAX = 20;
    static final int TREND_WINDOW = 5;
    static final double TREND_THRESHOLD = 0.1D;

    record PricePoint(int price, long tick) {}

    private final Map<String, Deque<PricePoint>> pricesByItem = new HashMap<>();

    void recordPrice(String itemType, int price, long tick) {
        String key = normalize(itemType);
        Deque<PricePoint> history = this.pricesByItem.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        history.addFirst(new PricePoint(Math.max(0, price), Math.max(0L, tick)));
        while (history.size() > PRICE_HISTORY_MAX) {
            history.removeLast();
        }
    }

    double getAveragePrice(String itemType) {
        Deque<PricePoint> history = this.pricesByItem.get(normalize(itemType));
        if (history == null || history.isEmpty()) {
            return 0.0D;
        }
        return history.stream().mapToInt(PricePoint::price).average().orElse(0.0D);
    }

    int getLatestPrice(String itemType) {
        Deque<PricePoint> history = this.pricesByItem.get(normalize(itemType));
        return history == null || history.isEmpty() ? 0 : history.peekFirst().price();
    }

    List<Integer> snapshot(String itemType, int window) {
        Deque<PricePoint> history = this.pricesByItem.get(normalize(itemType));
        if (history == null || history.isEmpty()) {
            return List.of();
        }
        return history.stream()
            .limit(Math.max(0, window))
            .map(PricePoint::price)
            .toList();
    }

    String analyzeTrend(String itemType) {
        List<Integer> prices = snapshot(itemType, TREND_WINDOW * 2);
        if (prices.size() < TREND_WINDOW) {
            return "stable";
        }
        int recentSize = Math.min(TREND_WINDOW, prices.size());
        List<Integer> recent = prices.subList(0, recentSize);
        List<Integer> previous = prices.subList(Math.max(0, prices.size() - recentSize), prices.size());
        double recentAverage = recent.stream().mapToInt(Integer::intValue).average().orElse(0.0D);
        double previousAverage = previous.stream().mapToInt(Integer::intValue).average().orElse(0.0D);
        if (previousAverage <= 0.0D) {
            return "stable";
        }
        double delta = (recentAverage - previousAverage) / previousAverage;
        if (delta >= TREND_THRESHOLD) {
            return "rising";
        }
        if (delta <= -TREND_THRESHOLD) {
            return "falling";
        }
        return "stable";
    }

    String emitCode(String itemType) {
        return "trade:price_memory:item=" + normalize(itemType)
            + ":avg=" + String.format(Locale.ROOT, "%.2f", getAveragePrice(itemType))
            + ":entries=" + this.pricesByItem.getOrDefault(normalize(itemType), new ArrayDeque<>()).size()
            + ":trend=" + analyzeTrend(itemType);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "item" : value.toLowerCase(Locale.ROOT);
    }
}
