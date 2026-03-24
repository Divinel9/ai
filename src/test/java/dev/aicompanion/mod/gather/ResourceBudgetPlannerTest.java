package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class ResourceBudgetPlannerTest {

    @Test
    void testBudgetPlanning() {
        ResourceBudgetPlanner planner = new ResourceBudgetPlanner();

        assertEquals(70, planner.planBudget("build", Map.of("oak_planks", 100)).get("oak_planks"));
        assertEquals(80, planner.planBudget("combat", Map.of("arrow", 100)).get("arrow"));
        assertEquals(90, planner.planBudget("utility", Map.of("coal", 100)).get("coal"));
    }
}
