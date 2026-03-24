package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatAdvancedPhase2Test {
    @Test
    void tacticalRetreatRequestsFallbackAtLowHealth() {
        CombatTacticalRetreat retreat = new CombatTacticalRetreat();
        assertTrue(retreat.plan(0.2D, true, 4.0D, false).retreat());
    }

    @Test
    void killStreakTrackerBuildsSurgeReward() {
        CombatKillStreakTracker tracker = new CombatKillStreakTracker();
        tracker.recordKill(1L);
        tracker.recordKill(20L);
        assertEquals("surge", tracker.recordKill(40L).rewardBand());
    }

    @Test
    void weaponDurabilityAlertFlagsSwapNeed() {
        CombatWeaponDurabilityAlert alert = new CombatWeaponDurabilityAlert();
        assertTrue(alert.evaluate(0.2D, true).swapNeeded());
    }
}
