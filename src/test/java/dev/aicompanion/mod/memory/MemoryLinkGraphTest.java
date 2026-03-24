package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryLinkGraphTest {

    @Test
    void testMemoryLinking() {
        MemoryLinkGraph graph = new MemoryLinkGraph();
        MemoryEvent a = new MemoryEvent(MemoryEventType.OBSERVATION, "gather wood", 2, 10L, BlockPos.ORIGIN);
        MemoryEvent b = new MemoryEvent(MemoryEventType.OBSERVATION, "build shelter", 2, 20L, new BlockPos(2, 64, 2));

        graph.linkMemories(a, b, MemoryLinkGraph.LINK_SPATIAL);

        assertEquals(1, graph.getLinkedMemories(a, 1).size());
    }

    @Test
    void testLinkedMemoryRetrieval() {
        MemoryLinkGraph graph = new MemoryLinkGraph();
        MemoryEvent a = new MemoryEvent(MemoryEventType.OBSERVATION, "gather wood", 2, 10L, BlockPos.ORIGIN);
        MemoryEvent b = new MemoryEvent(MemoryEventType.OBSERVATION, "build shelter", 2, 20L, new BlockPos(2, 64, 2));
        MemoryEvent c = new MemoryEvent(MemoryEventType.OBSERVATION, "combat danger", 4, 30L, new BlockPos(4, 64, 4));

        graph.linkMemories(a, b, MemoryLinkGraph.LINK_SPATIAL);
        graph.linkMemories(b, c, MemoryLinkGraph.LINK_TEMPORAL);

        List<String> linked = graph.getLinkedMemories(a, 3);

        assertEquals(2, linked.size());
        assertTrue(linked.stream().anyMatch(id -> id.contains("build shelter")));
        assertTrue(linked.stream().anyMatch(id -> id.contains("combat danger")));
    }
}
