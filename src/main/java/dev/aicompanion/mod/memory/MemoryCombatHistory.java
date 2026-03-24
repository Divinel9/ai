package dev.aicompanion.mod.memory;

public final class MemoryCombatHistory {
    public String build(MemorySystem memorySystem) {
        int combats = MemoryAdvancedReportSupport.typeCount(memorySystem, MemoryEventType.COMBAT) + MemoryAdvancedReportSupport.countByTokens(memorySystem, "combat", "attack", "damage");
        String hotspot = MemoryAdvancedReportSupport.busiestBucket(memorySystem, "combat", "attack", "damage");
        return "memory:combat_history:combats=" + combats + ":hotspot=" + hotspot + ":latest=" + MemoryAdvancedReportSupport.latestSummary(memorySystem, "combat", "attack", "damage");
    }
}
