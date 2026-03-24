package dev.aicompanion.mod.memory.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryStatisticsTest {
    @Test
    void returnsTypeDistributionAndTotalCount() {
        MemorySystem memory = new MemorySystem();
        for (int i = 0; i < 5; i++) {
            memory.record(MemoryEventType.POINT_OF_INTEREST, "poi:" + i, 1, i, BlockPos.ORIGIN);
        }
        for (int i = 0; i < 3; i++) {
            memory.record(MemoryEventType.HAZARD, "combat:" + i, 1, i, BlockPos.ORIGIN);
        }

        assertEquals(5, MemoryStatistics.getTypeDistribution(memory).get("point_of_interest"));
        assertEquals(8, MemoryStatistics.getTotalCount(memory));
    }
}
