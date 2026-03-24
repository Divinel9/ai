package dev.aicompanion.mod.gather;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Locale;

final class ResourceUsageTracker {
    static final int MAX_USAGE_RECORDS = 200;
    static final String USAGE_PURPOSE_BUILD = "usage.build";
    static final String USAGE_PURPOSE_CRAFT = "usage.craft";
    static final String USAGE_PURPOSE_COMBAT = "usage.combat";
    static final int PREDICTION_MIN_DATA_POINTS = 10;

    private final Deque<UsageRecord> usageRecords = new ArrayDeque<>();
    private long syntheticTick;

    void recordUsage(String itemType, int amount, String purpose) {
        if (itemType == null || itemType.isBlank() || amount <= 0 || purpose == null || purpose.isBlank()) {
            return;
        }
        this.syntheticTick += 20L;
        this.usageRecords.addLast(new UsageRecord(normalize(itemType), amount, normalize(purpose), this.syntheticTick));
        while (this.usageRecords.size() > MAX_USAGE_RECORDS) {
            this.usageRecords.removeFirst();
        }
    }

    int predictUsage(String itemType, long futureTicks) {
        String normalized = normalize(itemType);
        if (normalized.isBlank()) {
            return 0;
        }
        java.util.List<UsageRecord> matching = this.usageRecords.stream()
            .filter(record -> record.itemType().equals(normalized))
            .toList();
        if (matching.size() < PREDICTION_MIN_DATA_POINTS) {
            return matching.stream().mapToInt(UsageRecord::amount).sum();
        }
        long span = Math.max(20L, matching.getLast().tick() - matching.getFirst().tick());
        int total = matching.stream().mapToInt(UsageRecord::amount).sum();
        double perTick = total / (double) span;
        return (int) Math.ceil(perTick * Math.max(0L, futureTicks));
    }

    String emitCode(String itemType, long futureTicks) {
        return "gather:usage_predict:item=" + normalize(itemType) + ":count=" + predictUsage(itemType, futureTicks) + ":ticks=" + Math.max(0L, futureTicks);
    }

    Map<String, Integer> snapshotUsageByItem() {
        java.util.Map<String, Integer> totals = new java.util.LinkedHashMap<>();
        this.usageRecords.forEach(record -> totals.merge(record.itemType(), record.amount(), Integer::sum));
        return java.util.Map.copyOf(totals);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private record UsageRecord(String itemType, int amount, String purpose, long tick) {
    }
}
