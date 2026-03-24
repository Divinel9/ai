package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryConflictResolverTest {

    @Test
    void testConflictResolution() {
        MemoryConflictResolver resolver = new MemoryConflictResolver();
        BlockPos pos = new BlockPos(5, 64, 5);
        MemoryEvent older = new MemoryEvent(MemoryEventType.POINT_OF_INTEREST, "shelter old", 2, 10L, pos);
        MemoryEvent newer = new MemoryEvent(MemoryEventType.POINT_OF_INTEREST, "shelter new", 4, 20L, pos);

        MemoryEvent resolved = resolver.resolveConflict(older, newer, 25L);

        assertTrue(resolved.summary().contains("shelter new") || resolved.summary().contains("conflict."));
    }
}
