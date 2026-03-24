package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.memory.MemorySystem;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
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

    @Test
    void chainsGatherHarvestAndExploreActionsIntoUsefulFollowUps() {
        assertEquals(Optional.of("store-items"), AutonomousActivityController.chainedFollowUpForTest("GATHER_RESOURCE", true));
        assertEquals(Optional.of("sort-items"), AutonomousActivityController.chainedFollowUpForTest("GATHER_RESOURCE", false));
        assertEquals(Optional.of("cook-food"), AutonomousActivityController.chainedFollowUpForTest("HARVEST_RIPE_CROPS", true));
        assertEquals(Optional.of("scan-report"), AutonomousActivityController.chainedFollowUpForTest("EXPLORE_AREA", true));
    }

    @Test
    void picksIdlePatrolFollowAndObserveBasedOnContext() {
        assertEquals("idle-patrol", AutonomousActivityController.idleDecisionKeyForTest(false, true, 1));
        assertEquals("idle-follow", AutonomousActivityController.idleDecisionKeyForTest(true, false, 3));
        assertEquals("idle-observe", AutonomousActivityController.idleDecisionKeyForTest(false, false, 1));
        assertEquals("idle-sit", AutonomousActivityController.idleDecisionKeyForTest(false, false, 3));
    }

    @Test
    void gatesRiskyActionsByAutonomyAndOwnerAbsence() {
        assertFalse(AutonomousActivityController.allowsActionForAutonomyForTest(dev.aicompanion.mod.behavior.AutonomyLevel.CLOSE_SUPPORT, "GATHER_RESOURCE", false));
        assertFalse(AutonomousActivityController.allowsActionForAutonomyForTest(dev.aicompanion.mod.behavior.AutonomyLevel.BALANCED, "EXPLORE_AREA", false));
        assertTrue(AutonomousActivityController.allowsActionForAutonomyForTest(dev.aicompanion.mod.behavior.AutonomyLevel.BALANCED, "PATROL_AREA", true));
        assertFalse(AutonomousActivityController.allowsActionForAutonomyForTest(dev.aicompanion.mod.behavior.AutonomyLevel.BALANCED, "EXPLORE_AREA", true));
        assertTrue(AutonomousActivityController.allowsActionForAutonomyForTest(dev.aicompanion.mod.behavior.AutonomyLevel.INDEPENDENT, "EXPLORE_AREA", false));
    }

    @Test
    void restoresRecentEventHistoryFromNbt() {
        AutonomousActivityController controller = new AutonomousActivityController(null, null, null, null);
        NbtCompound root = new NbtCompound();
        NbtCompound state = new NbtCompound();
        state.putString("CurrentActivityStatus", "autonomy:state:key=patrol-base:action=patrol_area:score=2.00");
        state.put("History", new NbtList());
        NbtList events = new NbtList();
        events.add(NbtString.of("autonomy:event:type=start:key=patrol-base"));
        events.add(NbtString.of("autonomy:event:type=complete:key=patrol-base"));
        state.put("Events", events);
        state.put("Stats", new NbtList());
        state.put("Reserved", new NbtList());
        root.put("autonomous_state", state);

        controller.readNbt(root);

        assertEquals(Optional.of("autonomy:event:type=start:key=patrol-base"), controller.recentAutonomyEventCodes(1).stream().findFirst());
    }
}
