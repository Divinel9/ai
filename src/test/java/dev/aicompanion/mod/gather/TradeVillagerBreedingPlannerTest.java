package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeVillagerBreedingPlannerTest {
    @Test
    void testPlanVillagerBreeding() {
        TradeVillagerBreedingPlanner planner = new TradeVillagerBreedingPlanner();

        assertEquals("trade:villager_breeding:current=3:target=6:needed=3:beds=3", planner.emitCode(planner.planVillagerBreeding(3, 6)));
    }
}
