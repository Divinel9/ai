package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class NightCombatModifierTest {
    @Test
    void worldTimeInsideNightWindowReturnsTrue() {
        assertTrue(NightCombatModifier.isNight(14_000L));
    }

    @Test
    void worldTimeOutsideNightWindowReturnsFalse() {
        assertFalse(NightCombatModifier.isNight(6_000L));
    }

    @Test
    void nightAdjustsScanRangeByOnePointFive() {
        assertEquals(18.0D, NightCombatModifier.adjustedScanRange(12.0D, true));
    }
}
