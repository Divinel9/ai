package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class GatherResourcePlanningHelpersTest {
    @Test
    void testResourcePrioritization() {
        ResourcePriorityQueue queue = new ResourcePriorityQueue();

        queue.enqueueResource("diamond", 3, "task.low", ResourcePriorityQueue.PRIORITY_NORMAL);
        queue.enqueueResource("bread", 5, "task.high", ResourcePriorityQueue.PRIORITY_HIGH);

        assertTrue(queue.nextStatusCode().contains("item=bread"));
    }

    @Test
    void testDependencyChain() {
        CraftingDependencyResolver resolver = new CraftingDependencyResolver();

        Map<String, Integer> chain = resolver.resolveDependencyChain("diamond_pickaxe", 1);

        assertEquals(3, chain.get("diamond"));
        assertEquals(2, chain.get("stick"));
    }

    @Test
    void testMissingResources() {
        CraftingDependencyResolver resolver = new CraftingDependencyResolver();

        Map<String, Integer> missing = resolver.getMissingResources("stone_pickaxe", 1, Map.of("cobblestone", 1));

        assertEquals(2, missing.get("cobblestone"));
        assertEquals(2, missing.get("stick"));
    }

    @Test
    void testBatchOptimization() {
        SmeltingBatchOptimizer.SmeltingBatch batch = new SmeltingBatchOptimizer().optimizeBatch(
            Map.of("iron_ore", 12, "sand", 16),
            2
        );

        assertTrue(batch.statusCode().startsWith("smelt:batch:item=iron_ore"));
        assertEquals(2, batch.fuelUsed());
    }

    @Test
    void testSharingDecision() {
        ResourceSharingProtocol protocol = new ResourceSharingProtocol();

        assertTrue(protocol.shouldShareWithPlayer("bread", 8, 0, 10.0F));
        assertFalse(protocol.shouldShareWithPlayer("diamond", 1, 0, 100.0F));
    }

    @Test
    void testSurplusDetection() {
        Map<String, Integer> surplus = new SurplusDetector().detectSurplus(
            Map.of("cobblestone", 64, "diamond", 2),
            Map.of("diamond", 1)
        );

        assertTrue(surplus.containsKey("cobblestone"));
        assertFalse(surplus.containsKey("diamond"));
    }

    @Test
    void testShortageDetection() {
        ShortageWarningSystem shortageWarningSystem = new ShortageWarningSystem();
        Map<String, Integer> shortages = shortageWarningSystem.checkShortage(
            Map.of("bread", 1),
            Map.of("stone_pickaxe", 1, "food", 5)
        );

        assertTrue(shortages.containsKey("food"));
        assertEquals("food", shortageWarningSystem.prioritizeShortages(List.copyOf(shortages.keySet())).getFirst());
    }
}
