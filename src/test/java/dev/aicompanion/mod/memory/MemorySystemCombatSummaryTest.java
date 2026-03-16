package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemorySystemCombatSummaryTest {
    @Test
    void summarizesHostileTypeOutcomeBiases() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos pos = new BlockPos(0, 64, 0);
        memorySystem.recordActionOutcome("combat_zombie", true, 10L, pos, "win");
        memorySystem.recordActionOutcome("combat_zombie", false, 20L, pos, "loss");
        memorySystem.recordActionOutcome("combat_skeleton", true, 30L, pos, "win");

        assertTrue(memorySystem.summarizeHostileOutcomeBiases(1).getFirst().startsWith("zombie="));
        assertEquals("skeleton=1W/0L", memorySystem.summarizeHostileOutcomeBiases(2).getLast());
    }
}
