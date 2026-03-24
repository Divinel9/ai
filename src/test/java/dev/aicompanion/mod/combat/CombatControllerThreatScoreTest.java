package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatControllerThreatScoreTest {
    @Test
    void creeperScoresHighest() {
        int creeper = CombatController.computeThreatScore("minecraft:creeper", 30.0D);
        int zombie = CombatController.computeThreatScore("minecraft:zombie", 30.0D);
        assertTrue(creeper > zombie);
    }

    @Test
    void rangedScoresAboveMelee() {
        int skeleton = CombatController.computeThreatScore("minecraft:skeleton", 30.0D);
        int zombie = CombatController.computeThreatScore("minecraft:zombie", 30.0D);
        assertTrue(skeleton > zombie);
    }

    @Test
    void proximityBonusAppliedWhenClose() {
        int far = CombatController.computeThreatScore("minecraft:zombie", 30.0D);
        int close = CombatController.computeThreatScore("minecraft:zombie", 4.0D);
        assertEquals(20, close - far);
    }
}
