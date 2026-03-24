package dev.aicompanion.mod.memory;

import net.minecraft.util.math.BlockPos;

public final class MemoryIndexBuilder {
    public String build(MemorySystem memorySystem) {
        int types = memorySystem == null ? 0 : memorySystem.getTypeDistribution().size();
        int nearby = memorySystem == null ? 0 : memorySystem.findNearby(new BlockPos(0, 64, 0), 32, "").size();
        return "memory:index_builder:types=" + types + ":nearby=" + nearby + ":events=" + (memorySystem == null ? 0 : memorySystem.getTotalCount());
    }
}
