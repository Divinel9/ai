package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatAdvancedPhase1Test {
    @Test
    void comboTrackerBuildsTripleComboBonus() {
        CombatComboTracker tracker = new CombatComboTracker();
        tracker.recordHit(1L);
        tracker.recordHit(5L);
        CombatComboTracker.ComboState state = tracker.recordHit(10L);
        assertEquals(3, state.comboCount());
        assertTrue(state.bonusMultiplier() > 1.2D);
    }

    @Test
    void criticalHitDetectorFlagsAirStrike() {
        CombatCriticalHitDetector detector = new CombatCriticalHitDetector();
        assertTrue(detector.detect(true, false, false, 0.5D).critical());
    }

    @Test
    void mobWeaknessDatabaseResolvesBlazeWeakness() {
        CombatMobWeaknessDatabase database = new CombatMobWeaknessDatabase();
        assertEquals("snowball", database.lookup("blaze").weakness());
    }
}
