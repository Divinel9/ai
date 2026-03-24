package dev.aicompanion.mod.memory;

public final class MemoryTradeHistory {
    public String build(MemorySystem memorySystem) {
        int trades = MemoryAdvancedReportSupport.countByTokens(memorySystem, "trade", "merchant", "emerald");
        String hotspot = MemoryAdvancedReportSupport.busiestBucket(memorySystem, "trade", "merchant", "emerald");
        return "memory:trade_history:trades=" + trades + ":hotspot=" + hotspot + ":latest=" + MemoryAdvancedReportSupport.latestSummary(memorySystem, "trade", "merchant", "emerald");
    }
}
