package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

final class CombatControllerAutoRetreatTest {
    @Test
    void triggersAutoRetreatAtThirtyPercentHealth() {
        assertTrue(CombatController.shouldAutoRetreatForTest(6.0F, 20.0F));
        assertTrue(CombatController.shouldAutoRetreatForTest(5.0F, 20.0F));
        assertFalse(CombatController.shouldAutoRetreatForTest(7.0F, 20.0F));
        assertFalse(CombatController.shouldAutoRetreatForTest(20.0F, 20.0F));
    }

    @Test
    void combatMemorySummaryReflectsSuccessAndFailureOutcomes() {
        String successSummary = CombatController.buildCombatMemorySummaryForTest(2, Set.of("zombie", "skeleton"), 3, "");
        assertTrue(successSummary.contains("2마리 처치"));
        assertTrue(successSummary.contains("드랍 3개 획득"));
        assertTrue(successSummary.contains("zombie") || successSummary.contains("skeleton"));
        assertEquals(
            "전투 중단: 체력 부족으로 후퇴 (남은 체력=5)",
            CombatController.buildCombatMemorySummaryForTest(0, Set.of(), 0, "전투 중단: 체력 부족으로 후퇴 (남은 체력=5)")
        );
    }
}
