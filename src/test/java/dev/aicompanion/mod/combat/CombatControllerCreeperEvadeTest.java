package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatControllerCreeperEvadeTest {
    @Test
    void creeperTooCloseWhenWithinFourBlocks() {
        assertTrue(CombatController.isCreeperTooCloseForTest("minecraft:creeper", 15.9D));
        assertFalse(CombatController.isCreeperTooCloseForTest("minecraft:creeper", 16.0D));
    }

    @Test
    void nonCreeperDoesNotTriggerEvade() {
        assertFalse(CombatController.isCreeperTooCloseForTest("minecraft:zombie", 5.0D));
    }
}
