package dev.aicompanion.mod.gather.crafting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class CraftingQueueTest {
    @Test
    void craftsWhenMaterialsAreAvailable() {
        CraftingQueue queue = new CraftingQueue();
        assertTrue(queue.enqueue("diamond_pickaxe", 1));

        CraftingQueue.CraftingResult result = queue.processNext(Map.of("diamond", 3, "stick", 2));

        assertTrue(result.crafted());
        assertEquals("gather:craft:complete:item=diamond_pickaxe:count=1", result.statusCode());
    }
}
