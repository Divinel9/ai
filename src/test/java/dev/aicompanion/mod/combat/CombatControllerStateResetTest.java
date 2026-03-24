package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatControllerStateResetTest {
    @Test
    void cleanStateWhenAllZeroAndNoTarget() {
        assertTrue(CombatController.isCombatStateClean(0, 0, null));
    }

    @Test
    void dirtyStateWhenTargetPresent() {
        assertFalse(CombatController.isCombatStateClean(0, 0, "zombie"));
    }

    @Test
    void dirtyStateWhenTicksNonZero() {
        assertFalse(CombatController.isCombatStateClean(100, 0, null));
        assertFalse(CombatController.isCombatStateClean(0, 10, null));
    }
}
