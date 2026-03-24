package dev.aicompanion.mod.gather;

import java.util.ArrayDeque;
import java.util.Deque;

final class TradeJournal {
    static final int MAX_JOURNAL_SIZE = 200;
    static final int TRADE_JOURNAL_MAX = 200;

    record Entry(String merchantId, String item, int price, boolean success) {}
    record JournalEvent(String eventType, String detail, long tick) {}

    private final Deque<Entry> entries = new ArrayDeque<>();
    private final Deque<JournalEvent> events = new ArrayDeque<>();

    void logTrade(String merchantId, String item, int price, boolean success) {
        this.entries.addFirst(new Entry(normalize(merchantId), normalize(item), Math.max(0, price), success));
        while (this.entries.size() > TRADE_JOURNAL_MAX) {
            this.entries.removeLast();
        }
    }

    void logEntry(String eventType, String detail, long tick) {
        this.events.addFirst(new JournalEvent(normalize(eventType), normalize(detail), Math.max(0L, tick)));
        while (this.events.size() > TRADE_JOURNAL_MAX) {
            this.events.removeLast();
        }
    }

    java.util.List<JournalEvent> getRecentEntries(int count) {
        return this.events.stream().limit(Math.max(0, count)).toList();
    }

    String emitCode() {
        Entry latest = this.entries.peekFirst();
        if (latest == null) {
            return "trade:journal:entries=0:last=none";
        }
        return "trade:journal:entries=" + this.entries.size()
            + ":last=" + latest.merchantId() + "_" + latest.item() + "_" + latest.success();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
