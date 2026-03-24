package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemorySystemReasoningRuntimeTest {

    @Test
    void linksNearbyTemporalMemoriesAndReturnsChain() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos pos = new BlockPos(4, 64, 4);
        memorySystem.record(MemoryEventType.OBSERVATION, "gather wood", 2, 100L, pos);
        memorySystem.record(MemoryEventType.OBSERVATION, "build shelter", 3, 110L, new BlockPos(6, 64, 6));

        List<MemoryEvent> linked = memorySystem.getLinkedMemories(memorySystem.findRecentEvents(MemoryEventType.OBSERVATION, 1).getFirst(), 2);

        assertFalse(linked.isEmpty());
        assertTrue(linked.stream().anyMatch(event -> event.summary().contains("gather wood")));
    }

    @Test
    void predictsNextActionAndPreparationFromRecentMemories() {
        MemorySystem memorySystem = new MemorySystem();
        memorySystem.record(MemoryEventType.OBSERVATION, "mine ore vein", 2, 100L, BlockPos.ORIGIN);
        memorySystem.record(MemoryEventType.OBSERVATION, "dig staircase", 2, 110L, BlockPos.ORIGIN);
        memorySystem.record(MemoryEventType.OBSERVATION, "mine diamond ore", 3, 120L, BlockPos.ORIGIN);

        assertEquals(MemoryBehaviorPredictor.ACTION_MINE, memorySystem.predictNextMemoryAction());
        assertEquals(MemoryBehaviorPredictor.PREP_EQUIP_PICKAXE, memorySystem.predictPreparationAction());
    }

    @Test
    void tracksPoiDistancesAndSummaries() {
        MemorySystem memorySystem = new MemorySystem();
        memorySystem.rememberPointOfInterest("shelter", "home", BlockPos.ORIGIN, 10L);
        memorySystem.rememberPointOfInterest("mine", "shaft", new BlockPos(3, 64, 4), 20L);
        memorySystem.record(MemoryEventType.OBSERVATION, "mine ore", 2, 30L, BlockPos.ORIGIN);
        memorySystem.record(MemoryEventType.OBSERVATION, "build shelter", 2, 40L, BlockPos.ORIGIN);

        Map<String, Object> day = memorySystem.summarizeCurrentDayExperience(100L);

        assertEquals(5.0D, memorySystem.calculatePoiDistance("shelter@" + BlockPos.ORIGIN.asLong(), "mine@" + new BlockPos(3, 64, 4).asLong()), 0.0001D);
        assertEquals("shelter@" + BlockPos.ORIGIN.asLong(), memorySystem.findNearestPoiNode(new BlockPos(1, 64, 1), PoiNetworkGraph.POI_TYPE_HOME).orElseThrow());
        assertFalse(((List<?>) day.get("activities")).isEmpty());
    }
}
