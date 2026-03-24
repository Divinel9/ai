package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryCapacityManagerTest {

    @Test
    void testCapacityCheck() {
        MemoryCapacityManager manager = new MemoryCapacityManager();

        assertTrue(manager.checkCapacity(460, MemoryCapacityManager.MAX_MEMORIES));
    }

    @Test
    void testCleanup() {
        MemoryCapacityManager manager = new MemoryCapacityManager();
        List<MemoryEvent> retained = manager.cleanup(List.of(
            new MemoryEvent(MemoryEventType.OBSERVATION, "routine sort", 1, 10L, BlockPos.ORIGIN),
            new MemoryEvent(MemoryEventType.HAZARD, "combat danger", 5, 20L, BlockPos.ORIGIN),
            new MemoryEvent(MemoryEventType.POINT_OF_INTEREST, "discovered shelter", 4, 30L, BlockPos.ORIGIN)
        ), 0.67F);

        assertEquals(2, retained.size());
        assertTrue(retained.stream().anyMatch(event -> event.summary().contains("combat")));
    }
}
