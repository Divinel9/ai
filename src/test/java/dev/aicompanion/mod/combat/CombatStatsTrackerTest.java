package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.CombatStatsTracker;
import org.junit.jupiter.api.Test;

final class CombatStatsTrackerTest {
    @Test
    void testRecordBattle() {
        CombatStatsTracker tracker = new CombatStatsTracker();
        tracker.recordBattle(new CombatStatsTracker.CombatResult("zombie", true, 10, 5));
        assertEquals(1.0D, tracker.getWinRate("zombie"), 1.0E-6D);
    }

    @Test
    void testWinRate() {
        CombatStatsTracker tracker = new CombatStatsTracker();
        tracker.recordBattle(new CombatStatsTracker.CombatResult("zombie", true, 10, 5));
        tracker.recordBattle(new CombatStatsTracker.CombatResult("zombie", true, 10, 5));
        tracker.recordBattle(new CombatStatsTracker.CombatResult("zombie", true, 10, 5));
        tracker.recordBattle(new CombatStatsTracker.CombatResult("zombie", false, 5, 8));
        tracker.recordBattle(new CombatStatsTracker.CombatResult("zombie", false, 5, 8));
        assertEquals(0.6D, tracker.getWinRate("zombie"), 1.0E-6D);
    }

    @Test
    void testDamageTracking() {
        CombatStatsTracker tracker = new CombatStatsTracker();
        tracker.recordDamageTaken("skeleton", 4.0D);
        tracker.recordDamageTaken("skeleton", 8.0D);
        assertEquals(6.0D, tracker.getAverageDamageFrom("skeleton"), 1.0E-6D);
    }

    @Test
    void testCombatReadinessAssessment() {
        CombatStatsTracker tracker = new CombatStatsTracker();
        assertTrue(tracker.assessCombatReadiness(0.8D, 18, true, true) > 0.8D);
    }

    @Test
    void matchupSignalsReflectLossesDamageAndEquipmentReadiness() {
        CombatStatsTracker tracker = new CombatStatsTracker();
        tracker.recordBattle(new CombatStatsTracker.CombatResult("skeleton", false, 4, 9));
        tracker.recordBattle(new CombatStatsTracker.CombatResult("skeleton", false, 5, 11));
        tracker.recordBattle(new CombatStatsTracker.CombatResult("skeleton", true, 8, 6));
        tracker.recordDamageTaken("skeleton", 7.0D);
        tracker.recordDamageTaken("skeleton", 9.0D);

        assertTrue(tracker.estimateMatchupConfidence("skeleton") < 0.5D);
        assertTrue(tracker.estimatePressurePenalty("skeleton") > 0.5D);
        assertTrue(tracker.assessCombatReadinessFor("skeleton", 0.8D, 18, true, true)
            > tracker.assessCombatReadinessFor("skeleton", 0.4D, 8, false, false));
    }
}
