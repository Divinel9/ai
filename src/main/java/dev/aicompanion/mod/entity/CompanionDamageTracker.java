package dev.aicompanion.mod.entity;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public final class CompanionDamageTracker {
    private static final int MAX_RECORDS = 5;
    private final Deque<DamageRecord> records = new ArrayDeque<>();

    public void record(String source, float amount, long tick) {
        this.records.addLast(new DamageRecord(source, amount, tick));
        while (this.records.size() > MAX_RECORDS) this.records.removeFirst();
    }

    public List<DamageRecord> getRecords() {
        return List.copyOf(this.records);
    }

    public int size() {
        return this.records.size();
    }

    public float totalDamage() {
        return (float) this.records.stream().mapToDouble(DamageRecord::amount).sum();
    }

    public void clear() {
        this.records.clear();
    }

    public static int maxRecords() {
        return MAX_RECORDS;
    }

    public record DamageRecord(String source, float amount, long tick) {}
}
