package dev.aicompanion.mod.observation.report;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ResourceGatheringReport {
    private final Map<String, Integer> gatherCounts = new LinkedHashMap<>();
    private String rarestFound = "none";
    private int totalGathered;

    public String generate(Map<String, Integer> resources, String rarest) {
        try {
            this.gatherCounts.clear();
            this.totalGathered = 0;
            if (resources != null) {
                for (Map.Entry<String, Integer> entry : resources.entrySet()) {
                    if (entry.getKey() != null && !entry.getKey().isBlank()) {
                        int count = Math.max(0, entry.getValue() == null ? 0 : entry.getValue());
                        this.gatherCounts.put(entry.getKey().trim(), count);
                        this.totalGathered += count;
                    }
                }
            }
            this.rarestFound = rarest == null || rarest.isBlank() ? "none" : rarest.trim();
            return statusCode();
        } catch (Exception e) {
            return "report:resource_gathering:error";
        }
    }

    public String getMostGathered() {
        if (this.gatherCounts.isEmpty()) {
            return "none";
        }
        return this.gatherCounts.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("none");
    }

    public int getEfficiencyPercent() {
        int uniqueTypes = this.gatherCounts.size();
        if (uniqueTypes == 0) {
            return 0;
        }
        return Math.min(100, uniqueTypes * 10 + this.totalGathered / 10);
    }

    public String summary() {
        return "Most: " + getMostGathered() + ", rarest: " + this.rarestFound
            + ", total: " + this.totalGathered + ", efficiency: " + getEfficiencyPercent() + "%.";
    }

    public String statusCode() {
        return "report:resource_gathering:most=" + getMostGathered()
            + ":rarest=" + this.rarestFound
            + ":total=" + this.totalGathered
            + ":efficiency=" + getEfficiencyPercent();
    }
}
