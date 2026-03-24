package dev.aicompanion.mod.memory;

public final class MemoryPortalMap {
    public String build(MemorySystem memorySystem) {
        int portals = MemoryAdvancedReportSupport.countByTokens(memorySystem, "portal", "nether", "end_gateway", "end_portal");
        int poi = memorySystem == null ? 0 : memorySystem.findPointsOfInterest("portal").size();
        return "memory:portal_map:count=" + portals + ":poi=" + poi + ":latest=" + MemoryAdvancedReportSupport.latestSummary(memorySystem, "portal", "nether", "end_gateway", "end_portal");
    }
}
