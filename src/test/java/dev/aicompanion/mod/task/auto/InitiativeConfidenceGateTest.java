package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

final class InitiativeConfidenceGateTest {
    @Test
    void testLowConfidenceNoInitiative() {
        assertFalse(new InitiativeConfidenceGate().shouldTakeInitiative(3, 0.2D, 0.1D));
    }

    @Test
    void playerSpecificAutonomyAndCooldownAreApplied() {
        InitiativeConfidenceGate gate = new InitiativeConfidenceGate();
        UUID playerId = UUID.randomUUID();

        assertTrue(gate.setAutonomyLevel(playerId, 0, 10L));
        assertEquals(0, gate.getAutonomyLevel(playerId));
        assertFalse(gate.shouldTakeInitiative(playerId, 0.95D, 0.1D, 20L));
        assertFalse(gate.setAutonomyLevel(playerId, 4, 50L));
        assertTrue(gate.setAutonomyLevel(playerId, 4, 120L));
        assertTrue(gate.shouldTakeInitiative(playerId, 0.95D, 0.1D, 221L));
    }
}
