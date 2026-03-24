package dev.aicompanion.mod.gather;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

final class TradeEmeraldBalanceTracker {
    static final int BALANCE_UPDATE_INTERVAL = 100;
    static final int HISTORY_SIZE = 100;
    static final int LOW_BALANCE_WARNING = 10;
    static final int BALANCE_HISTORY_MAX = 100;

    private final Deque<Integer> history = new ArrayDeque<>();

    void trackBalance(int current) {
        history.addFirst(Math.max(0, current));
        while (history.size() > BALANCE_HISTORY_MAX) {
            history.removeLast();
        }
    }

    List<Integer> getBalanceHistory(int entries) {
        return new ArrayList<>(history).subList(0, Math.min(Math.max(0, entries), history.size()));
    }

    int netChange(int window) {
        List<Integer> recent = getBalanceHistory(Math.max(2, window));
        if (recent.size() < 2) {
            return 0;
        }
        return recent.getFirst() - recent.getLast();
    }

    String emitCode() {
        int latest = history.isEmpty() ? 0 : history.peekFirst();
        return "trade:balance:entries=" + history.size()
            + ":latest=" + latest;
    }
}
