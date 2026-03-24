package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class UtilityFlowerPotPlannerTest {
    @Test
    void testPlanDecoration() {
        UtilityFlowerPotPlanner planner = new UtilityFlowerPotPlanner();
        assertEquals("utility:flower_pot:pots=3:flower=dandelion", planner.planDecoration(List.of("dandelion", "poppy"), 3));
    }
}
