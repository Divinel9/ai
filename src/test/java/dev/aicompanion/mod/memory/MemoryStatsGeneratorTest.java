package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryStatsGeneratorTest {

    @Test
    void testStatsGeneration() {
        MemorySystem system = new MemorySystem();
        system.record(MemoryEventType.OBSERVATION, "gather wood", 2, 10L, BlockPos.ORIGIN);
        system.record(MemoryEventType.HAZARD, "combat danger", 4, 20L, BlockPos.ORIGIN);

        Map<String, Object> stats = new MemoryStatsGenerator().generateStats(system);

        assertEquals(2, stats.get(MemoryStatsGenerator.STAT_TOTAL));
        assertTrue(stats.containsKey(MemoryStatsGenerator.STAT_BY_TYPE));
    }
}
