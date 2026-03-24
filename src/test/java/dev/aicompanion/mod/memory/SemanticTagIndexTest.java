package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class SemanticTagIndexTest {

    @Test
    void testMemoryIndexing() {
        SemanticTagIndex index = new SemanticTagIndex();
        MemoryEvent event = new MemoryEvent(MemoryEventType.HAZARD, "combat danger near cave", 4, 20L, BlockPos.ORIGIN);

        index.indexMemory(event, index.autoTag(event));

        List<MemoryEvent> matches = index.searchByTag(SemanticTagIndex.TAG_COMBAT, 5);

        assertEquals(1, matches.size());
        assertEquals(event, matches.getFirst());
    }

    @Test
    void testTagSearch() {
        SemanticTagIndex index = new SemanticTagIndex();
        MemoryEvent older = new MemoryEvent(MemoryEventType.POINT_OF_INTEREST, "discovered shelter", 3, 10L, BlockPos.ORIGIN);
        MemoryEvent newer = new MemoryEvent(MemoryEventType.POINT_OF_INTEREST, "discovered rare shelter", 4, 30L, BlockPos.ORIGIN);

        index.indexMemory(older, index.autoTag(older));
        index.indexMemory(newer, index.autoTag(newer));

        List<MemoryEvent> matches = index.searchByTag("discovery", 1);

        assertEquals(1, matches.size());
        assertEquals(newer, matches.getFirst());
        assertTrue(index.searchByTag("tag.explore", 5).isEmpty() || index.searchByTag("tag.discovery", 5).size() >= 1);
    }

    @Test
    void testAutoTagging() {
        SemanticTagIndex index = new SemanticTagIndex();
        MemoryEvent event = new MemoryEvent(MemoryEventType.POINT_OF_INTEREST, "discovered shelter near cave", 4, 20L, BlockPos.ORIGIN);

        List<String> tags = index.autoTag(event);

        assertTrue(tags.size() <= SemanticTagIndex.AUTO_TAG_MAX);
        assertTrue(tags.contains(SemanticTagIndex.TAG_DISCOVERY));
    }
}
