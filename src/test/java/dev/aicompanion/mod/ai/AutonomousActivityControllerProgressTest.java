package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.memory.MemorySystem;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AutonomousActivityControllerProgressTest {
    @Test
    void convertsVerifiedGatherFailureIntoResourceScoutTarget() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos origin = BlockPos.ORIGIN;
        memorySystem.recordActionOutcome("gather_coal", false, 10L, origin, "Verified gather failed for coal: No matching gather target remained nearby before collecting 3 coal");
        memorySystem.recordActionOutcome("gather_resource", false, 10L, origin, "No matching gather target remained nearby before collecting 3 coal");

        assertTrue(AutonomousActivityController.shouldExploreForFailedResourceForTest(memorySystem, "coal"));
        assertEquals(Optional.of("coal"), AutonomousActivityController.preferredResourceScoutTargetForTest(memorySystem, 30L, 8, false));
    }

    @Test
    void avoidsResourceScoutWhenInventoryIsPressuredOrExplorationIsCoolingDown() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos origin = BlockPos.ORIGIN;
        memorySystem.recordActionOutcome("gather_stone", false, 10L, origin, "Verified gather failed for stone: No matching gather target remained nearby before collecting 4 stone");
        memorySystem.recordActionOutcome("gather_resource", false, 10L, origin, "No matching gather target remained nearby before collecting 4 stone");
        memorySystem.setActionCooldown("explore_area", 50L);

        assertEquals(Optional.empty(), AutonomousActivityController.preferredResourceScoutTargetForTest(memorySystem, 20L, 8, false));
        assertEquals(Optional.empty(), AutonomousActivityController.preferredResourceScoutTargetForTest(memorySystem, 80L, 3, false));
        assertEquals(Optional.empty(), AutonomousActivityController.preferredResourceScoutTargetForTest(memorySystem, 80L, 8, true));
    }

    @Test
    void ignoresResourcesWithStrongerSuccessHistoryThanFailureHistory() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos origin = BlockPos.ORIGIN;
        memorySystem.recordActionOutcome("gather_wood", true, 10L, origin, "wood ok");
        memorySystem.recordActionOutcome("gather_wood", true, 20L, origin, "wood ok");
        memorySystem.recordActionOutcome("gather_wood", false, 30L, origin, "Verified gather failed for wood: No matching gather target remained nearby before collecting 2 wood");

        assertFalse(AutonomousActivityController.shouldExploreForFailedResourceForTest(memorySystem, "wood"));
    }
}

