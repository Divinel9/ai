package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class UtilitySmithingPlannerTest {
    @Test
    void testPlanUpgrade() {
        UtilitySmithingPlanner planner = new UtilitySmithingPlanner();

        assertEquals(
            "utility:smithing:tool=pickaxe:from=diamond:to=netherite:template=netherite_upgrade",
            planner.planUpgrade("pickaxe", "diamond", "netherite")
        );
    }
}
