package dev.aicompanion.mod.memory;

public final class MemoryBuildingRecord {
    public BuildingReport build(MemorySystem memorySystem) {
        if (memorySystem == null) {
            return new BuildingReport(0, 0, "memory:building:events=0:stats=0:top=none");
        }
        int events = 0;
        java.util.Map<String, Integer> structures = new java.util.LinkedHashMap<>();
        for (MemoryEvent event : memorySystem.snapshot()) {
            String summary = event.summary().toLowerCase(java.util.Locale.ROOT);
            if (summary.contains("build") || summary.contains("placed") || summary.contains("structure")) {
                events++;
                for (String token : java.util.List.of("house", "bridge", "tower", "wall", "roof", "farm")) {
                    if (summary.contains(token)) {
                        structures.merge(token, 1, Integer::sum);
                    }
                }
            }
        }
        int buildingStats = memorySystem.getStatsForPeriod("building", 0L, Long.MAX_VALUE).size();
        String top = structures.isEmpty() ? "none" : structures.entrySet().stream().max(java.util.Map.Entry.comparingByValue()).map(java.util.Map.Entry::getKey).orElse("none");
        String statusCode = "memory:building:events=" + events
            + ":stats=" + buildingStats
            + ":top=" + top;
        return new BuildingReport(events, buildingStats, statusCode);
    }

    public record BuildingReport(int eventCount, int statCount, String statusCode) {
        public BuildingReport {
            eventCount = Math.max(0, eventCount);
            statCount = Math.max(0, statCount);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:building:events=0:stats=0:top=none"
                : statusCode;
        }
    }
}
