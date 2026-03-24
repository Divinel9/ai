package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class TradeHistoryRecorder {
    static final int HISTORY_MAX_SIZE = 200;
    static final int RECORD_DETAIL_LEVEL = 2;
    static final long CLEANUP_INTERVAL = 6000L;
    static final int MAX_HISTORY = 100;
    static final int TRADE_HISTORY_MAX = 500;

    record TradeRecord(String villagerId, String input, int inputCount, String output, int outputCount, long tick) {}

    private final List<TradeRecord> history = new ArrayList<>();

    void record(TradeRecord entry) {
        if (entry == null) {
            return;
        }
        this.history.add(entry);
        while (this.history.size() > HISTORY_MAX_SIZE) {
            this.history.remove(0);
        }
    }

    void logTrade(String villagerId, String itemType, int quantity, int price, long tick) {
        record(new TradeRecord(
            normalize(villagerId),
            normalize(itemType),
            Math.max(0, price),
            "emerald",
            Math.max(0, quantity),
            Math.max(0L, tick)
        ));
    }

    List<TradeRecord> getHistory() {
        return List.copyOf(this.history);
    }

    double getTotalProfit() {
        return this.history.stream()
            .mapToDouble(entry -> Math.max(0, entry.outputCount()) - Math.max(0, entry.inputCount()))
            .sum();
    }

    String emitCode() {
        return "trade:history:count=" + this.history.size()
            + ":profit=" + String.format(Locale.ROOT, "%.1f", getTotalProfit());
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }
}
