package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class UtilityElytraMaintenancePlannerTest {
    @Test
    void testCheckDurability() {
        UtilityElytraMaintenancePlanner planner = new UtilityElytraMaintenancePlanner();
        assertEquals("utility:elytra:durability=120:max=432", planner.checkDurability(120));
    }
}
