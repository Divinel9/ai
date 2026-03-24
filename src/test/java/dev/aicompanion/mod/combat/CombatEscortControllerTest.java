package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatEscortControllerTest {
    @Test
    void interceptsWhenThreatIsCloseToOwner() {
        CombatEscortController controller = new CombatEscortController();

        CombatEscortController.EscortPlan plan = controller.plan(true, 2.0D, true, 4.0D, false);

        assertTrue(plan.shouldReposition());
        assertEquals("escort:intercept", plan.summaryCode());
    }
}
