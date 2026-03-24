package dev.aicompanion.mod.memory;

import net.minecraft.util.math.BlockPos;

public final class MemoryQueryEngine {
    public String build(MemorySystem memorySystem) {
        BlockPos anchor = new BlockPos(0, 64, 0);
        int nearby = memorySystem == null ? 0 : memorySystem.queryByArea(anchor, 32).size();
        int recent = memorySystem == null ? 0 : memorySystem.queryByTimeRange(Math.max(0L, MemoryAdvancedReportSupport.latestTick(memorySystem) - 24000L), MemoryAdvancedReportSupport.latestTick(memorySystem)).size();
        return "memory:query_engine:nearby=" + nearby + ":recent=" + recent + ":total=" + (memorySystem == null ? 0 : memorySystem.getTotalCount());
    }
}
