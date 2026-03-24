package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.PriorityQueue;

final class TradePriorityQueue {
    static final int TRADE_QUEUE_MAX = 30;

    record PriorityTrade(String tradeId, int priority) {}

    private final PriorityQueue<PriorityTrade> queue =
        new PriorityQueue<>(Comparator.comparingInt(PriorityTrade::priority));

    void enqueue(String tradeId, int priority) {
        if (this.queue.size() >= TRADE_QUEUE_MAX) {
            return;
        }
        this.queue.add(new PriorityTrade(normalize(tradeId), Math.max(0, priority)));
    }

    PriorityTrade dequeue() {
        return this.queue.poll();
    }

    String emitCode(PriorityTrade trade) {
        PriorityTrade safeTrade = trade == null ? new PriorityTrade("none", TRADE_QUEUE_MAX) : trade;
        return "trade:priority_queue:item=" + safeTrade.tradeId() + ":priority=" + safeTrade.priority();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "trade" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
