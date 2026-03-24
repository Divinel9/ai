package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemorySystem;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AutoScoutAheadTest {
    @Test
    void testDangerAheadReported() {
        MemorySystem memorySystem = new MemorySystem();
        memorySystem.rememberPointOfInterest("hazard", "lava_pool", new BlockPos(4, 0, 0), 0L);
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getBlockPos()).thenReturn(BlockPos.ORIGIN);
        Mockito.when(companion.getMemorySystem()).thenReturn(memorySystem);

        AutoScoutAhead.ScoutReport report = new AutoScoutAhead().scoutAhead(companion, new BlockPos(8, 0, 0), 8);

        assertTrue(report.dangerAhead());
        assertEquals(1, report.hazardCount());
    }
}
