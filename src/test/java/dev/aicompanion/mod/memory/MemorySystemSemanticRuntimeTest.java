package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemorySystemSemanticRuntimeTest {

    @Test
    void recordsSemanticTagsAndAllowsSemanticSearch() {
        MemorySystem memorySystem = new MemorySystem();
        memorySystem.record(MemoryEventType.POINT_OF_INTEREST, "discovered shelter", 3, 100L, BlockPos.ORIGIN);

        List<MemoryEvent> matches = memorySystem.searchBySemanticTag(SemanticTagIndex.TAG_DISCOVERY, 5);

        assertEquals(1, matches.size());
        assertEquals("discovered shelter", matches.getFirst().summary());
    }

    @Test
    void mergesDuplicateMemoriesAndBuildsSpatialHotspots() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos pos = new BlockPos(8, 64, 8);
        memorySystem.record(MemoryEventType.OBSERVATION, "gather:item=coal", 2, 100L, pos);
        memorySystem.record(MemoryEventType.OBSERVATION, "gather:item=coal", 2, 120L, new BlockPos(10, 64, 8));
        memorySystem.record(MemoryEventType.OBSERVATION, "gather:item=coal", 2, 140L, new BlockPos(12, 64, 8));

        List<MemoryEvent> gatherMatches = memorySystem.findByTag("gather", 5);
        List<String> hotspots = memorySystem.identifySpatialHotspots(SemanticTagIndex.TAG_GATHER, 5);

        assertEquals(1, gatherMatches.size());
        assertTrue(gatherMatches.getFirst().summary().contains(":merged="));
        assertEquals(1, hotspots.size());
    }

    @Test
    void retainsHighImportanceMemoryWhenRoutineMemoriesOverflow() {
        MemorySystem memorySystem = new MemorySystem();
        memorySystem.record(MemoryEventType.HAZARD, "combat danger", 5, 1L, BlockPos.ORIGIN);
        for (int i = 0; i < 300; i++) {
            memorySystem.record(MemoryEventType.OBSERVATION, "routine:slot=" + i, 1, 10L + i, new BlockPos(i, 64, i));
        }

        List<MemoryEvent> matches = memorySystem.searchBySemanticTag(SemanticTagIndex.TAG_COMBAT, 5);

        assertEquals(1, matches.size());
        assertTrue(matches.getFirst().summary().contains("combat"));
    }
}
