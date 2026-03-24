package dev.aicompanion.mod.memory;

public final class MemoryMobEncounterLog {
    public MobReport build(MemorySystem memorySystem) {
        if (memorySystem == null) {
            return new MobReport(0, 0, "memory:mob:combat=0:hazard=0:top=none");
        }
        int combatEvents = 0;
        int hazardEvents = 0;
        java.util.Map<String, Integer> mobs = new java.util.LinkedHashMap<>();
        for (MemoryEvent event : memorySystem.snapshot()) {
            String summary = event.summary().toLowerCase(java.util.Locale.ROOT);
            if (event.type() == MemoryEventType.COMBAT || summary.contains("mob") || summary.contains("zombie") || summary.contains("skeleton") || summary.contains("creeper")) {
                combatEvents++;
            }
            if (event.type() == MemoryEventType.HAZARD) {
                hazardEvents++;
            }
            for (String mob : java.util.List.of("zombie", "skeleton", "creeper", "spider", "enderman", "warden")) {
                if (summary.contains(mob)) {
                    mobs.merge(mob, 1, Integer::sum);
                }
            }
        }
        String topMob = mobs.isEmpty() ? "none" : mobs.entrySet().stream().max(java.util.Map.Entry.comparingByValue()).map(java.util.Map.Entry::getKey).orElse("none");
        String statusCode = "memory:mob:combat=" + combatEvents
            + ":hazard=" + hazardEvents
            + ":top=" + topMob;
        return new MobReport(combatEvents, hazardEvents, statusCode);
    }

    public record MobReport(int combatEvents, int hazardEvents, String statusCode) {
        public MobReport {
            combatEvents = Math.max(0, combatEvents);
            hazardEvents = Math.max(0, hazardEvents);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:mob:combat=0:hazard=0:top=none"
                : statusCode;
        }
    }
}
