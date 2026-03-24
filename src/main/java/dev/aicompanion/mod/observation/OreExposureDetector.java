package dev.aicompanion.mod.observation;

import java.util.LinkedHashMap;
import java.util.Map;

public record OreExposureDetector(String primaryOre, int exposedCount, String priority, boolean reachable) {
    public OreExposureDetector {
        primaryOre = ObservationAdapterSupport.normalizeToken(primaryOre);
        exposedCount = Math.max(0, exposedCount);
        priority = priority == null || priority.isBlank() ? "none" : priority;
    }

    public static OreExposureDetector analyze(Map<String, Integer> exposedOreCounts, boolean reachable) {
        Map<String, Integer> safeCounts = exposedOreCounts == null ? Map.of() : new LinkedHashMap<>(exposedOreCounts);
        String primary = ObservationAdapterSupport.dominantKey(safeCounts);
        int total = ObservationAdapterSupport.sumCounts(safeCounts);
        String priority;
        if (safeCounts.containsKey("diamond_ore")) {
            priority = "critical";
        } else if (safeCounts.containsKey("ancient_debris") || safeCounts.containsKey("emerald_ore")) {
            priority = "high";
        } else if (safeCounts.containsKey("gold_ore") || safeCounts.containsKey("iron_ore")) {
            priority = "medium";
        } else {
            priority = total > 0 ? "low" : "none";
        }
        return new OreExposureDetector(primary, total, priority, reachable);
    }

    public String summary() {
        return "ore=" + this.primaryOre + ",count=" + this.exposedCount + ",priority=" + this.priority + ",reachable=" + this.reachable;
    }

    public String statusCode() {
        return "observation:ore_exposure:ore=" + this.primaryOre
            + ":count=" + this.exposedCount
            + ":priority=" + this.priority
            + ":reachable=" + this.reachable;
    }
}
