package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatAllyCoordinatorTest {
    @Test
    void coordinatesForSharedTarget() {
        CombatAllyCoordinator coordinator = new CombatAllyCoordinator();

        CombatAllyCoordinator.AllyPlan plan = coordinator.plan(2, false, true);

        assertTrue(plan.shouldCoordinate());
        assertEquals("combat:ally:focus_fire", plan.summaryCode());
    }
}
