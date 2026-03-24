package dev.aicompanion.mod.memory;

public final class MemoryEnchantmentLog {
    public String build(MemorySystem memorySystem) {
        int entries = MemoryAdvancedReportSupport.countByTokens(memorySystem, "enchant", "enchanted", "anvil", "book");
        return "memory:enchantment_log:entries=" + entries + ":latest=" + MemoryAdvancedReportSupport.latestSummary(memorySystem, "enchant", "enchanted", "anvil", "book") + ":positions=" + MemoryAdvancedReportSupport.uniquePositions(memorySystem, "enchant", "enchanted", "anvil", "book");
    }
}
