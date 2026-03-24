package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.CombatDisengageDecision;
import org.junit.jupiter.api.Test;

final class CombatDisengageDecisionTest {
    @Test void testDynamicDisengage() {
        assertTrue(new CombatDisengageDecision().shouldDisengage(0.25D, 4, 0.2D));
    }
}
