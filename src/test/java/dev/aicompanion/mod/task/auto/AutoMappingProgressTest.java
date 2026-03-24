package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.memory.MemorySystem;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AutoMappingProgressTest {
    @Test
    void testExplorationPercentCalculated() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos center = BlockPos.ORIGIN;
        memorySystem.recordVisitedPosition(center);
        memorySystem.recordVisitedPosition(center.add(16, 0, 0));

        AutoMappingProgress progress = new AutoMappingProgress(memorySystem);

        assertEquals(0.5f, progress.getExplorationPercent(center, 1), 0.0001f);
    }
}
