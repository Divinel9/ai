package dev.aicompanion.mod.relationship;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public final class RelationshipGiftHistory {
    private final Deque<GiftRecord> records = new ArrayDeque<>();

    public GiftRecord record(String itemKey, double appreciation, long tick) {
        GiftRecord record = new GiftRecord(itemKey == null ? "unknown" : itemKey, Math.max(0.0D, appreciation), tick);
        this.records.addLast(record);
        while (this.records.size() > 20) {
            this.records.removeFirst();
        }
        return record;
    }

    public List<GiftRecord> records() {
        return List.copyOf(this.records);
    }

    public record GiftRecord(String itemKey, double appreciation, long tick) {
    }
}
