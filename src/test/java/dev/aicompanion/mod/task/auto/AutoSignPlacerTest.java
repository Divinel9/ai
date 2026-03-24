package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AutoSignPlacerTest {
    @Test
    void testMineEntranceSignPlanned() {
        AutoSignPlacer placer = new AutoSignPlacer();
        AutoSignPlacer.SignPlacement placement = placer.planSign("mine entrance", BlockPos.ORIGIN).orElseThrow();

        assertEquals("mine entrance", placement.message());
        assertEquals(BlockPos.ORIGIN, placement.location());
        assertEquals("buddy#1", placer.ensureUniqueName("buddy", java.util.List.of("buddy")));
    }
}
