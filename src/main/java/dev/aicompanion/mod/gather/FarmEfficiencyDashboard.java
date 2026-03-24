package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class FarmEfficiencyDashboard {
    private static final long HOUR_TICKS = 72000L;

    record HarvestRecord(String cropType, int count, long tick) {}
    record FarmStats(double harvestPerHour, Map<String, Integer> cropDistribution, String topCrop) {}

    private final List<HarvestRecord> harvests = new ArrayList<>();

    void recordHarvest(String cropType, int count, long tick) {
        this.harvests.add(new HarvestRecord(normalize(cropType), Math.max(0, count), tick));
    }

    FarmStats getEfficiency() {
        if (this.harvests.isEmpty()) {
            return new FarmStats(0.0D, Map.of(), "");
        }
        Map<String, Integer> distribution = new LinkedHashMap<>();
        int total = 0;
        long firstTick = this.harvests.getFirst().tick();
        long lastTick = this.harvests.getLast().tick();
        for (HarvestRecord record : this.harvests) {
            distribution.merge(record.cropType(), record.count(), Integer::sum);
            total += record.count();
        }
        long elapsed = Math.max(1L, lastTick - firstTick);
        double rate = total * (double) HOUR_TICKS / elapsed;
        String topCrop = distribution.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("");
        return new FarmStats(rate, distribution, topCrop);
    }

    String toStatusCode(FarmStats stats) {
        return "farming:efficiency:rate=" + Math.round(stats.harvestPerHour()) + ":top_crop=" + normalize(stats.topCrop());
    }

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(java.util.Locale.ROOT);
    }
}
