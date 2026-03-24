package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class SharedDangerBonderTest {
    @Test
    void testSharedCombatBonding() {
        RelationshipState state = new RelationshipState();
        new SharedDangerBonder().onSharedCombat(state, 6, 50.0D);
        assertTrue(state.trust() > 10);
        assertTrue(state.cooperation() > 5);
    }

    @Test
    void testNearDeathSurvivalBond() {
        RelationshipState state = new RelationshipState();
        new SharedDangerBonder().onNearDeathSurvival(state, 0.1D);
        assertTrue(state.trust() > 10);
    }
}
