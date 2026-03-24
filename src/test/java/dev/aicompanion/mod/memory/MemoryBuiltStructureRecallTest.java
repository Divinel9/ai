package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.build.evolution.BlockPlacement;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryBuiltStructureRecallTest {
    @Test
    void latestBuiltStructureIdTracksMostRecentSnapshot() {
        MemorySystem memorySystem = new MemorySystem();

        memorySystem.rememberBuiltStructure("house", BlockPos.ORIGIN, List.of(new BlockPlacement("oak_planks", BlockPos.ORIGIN)), 10L);
        memorySystem.rememberBuiltStructure("tower", new BlockPos(10, 64, 10), List.of(new BlockPlacement("stone", new BlockPos(10, 64, 10))), 20L);

        assertEquals("tower", memorySystem.findLatestBuiltStructureId().orElseThrow());
    }

    @Test
    void emptyBuiltStructureMemoryReturnsEmpty() {
        MemorySystem memorySystem = new MemorySystem();

        assertTrue(memorySystem.findLatestBuiltStructureId().isEmpty());
    }
}
