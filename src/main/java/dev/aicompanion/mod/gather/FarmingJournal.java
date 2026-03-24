package dev.aicompanion.mod.gather;

import java.util.ArrayDeque;
import java.util.Deque;

final class FarmingJournal {
    static final int JOURNAL_MAX_ENTRIES = 200;

    record JournalEntry(long gameTick, String kind, String detail) {}

    private final Deque<JournalEntry> entries = new ArrayDeque<>();

    void record(long gameTick, String kind, String detail) {
        this.entries.addFirst(new JournalEntry(Math.max(0L, gameTick), normalize(kind), normalize(detail)));
        while (this.entries.size() > JOURNAL_MAX_ENTRIES) {
            this.entries.removeLast();
        }
    }

    void logEvent(String eventType, String detail, long tick) {
        record(tick, eventType, detail);
    }

    java.util.List<JournalEntry> getRecentEntries(int count) {
        int limit = Math.max(0, count);
        return this.entries.stream().limit(limit).toList();
    }

    int size() {
        return this.entries.size();
    }

    String emitCode() {
        JournalEntry latest = this.entries.peekFirst();
        if (latest == null) {
            return "farm:journal:entries=0:last=none";
        }
        return "farm:journal:entries=" + this.entries.size() + ":last=" + latest.kind() + "_" + latest.detail();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "none" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
