package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.dialogue.RegistryLexicon;
import org.junit.jupiter.api.Test;

final class CombatControllerKitingTest {
    @Test
    void recognizesRangedHostilesFromRegistryLexicon() {
        assertTrue(RegistryLexicon.isRangedHostile("skeleton"));
        assertTrue(RegistryLexicon.isRangedHostile("pillager"));
        assertFalse(RegistryLexicon.isRangedHostile("zombie"));
    }

    @Test
    void entersKitingModeForVisibleRangedThreat() {
        assertTrue(CombatController.shouldEnterKitingModeForTest("skeleton", 6.0D, true));
        assertFalse(CombatController.shouldEnterKitingModeForTest("zombie", 6.0D, true));
        assertFalse(CombatController.shouldEnterKitingModeForTest("skeleton", 2.5D, true));
        assertFalse(CombatController.shouldEnterKitingModeForTest("skeleton", 6.0D, false));
    }

    @Test
    void kitingDirectionTickFlipsAfterWindowExpires() {
        assertEquals(11, CombatController.nextKitingDirectionTickForTest(12));
        assertEquals(-12, CombatController.nextKitingDirectionTickForTest(1));
        assertEquals(-11, CombatController.nextKitingDirectionTickForTest(-12));
    }

    @Test
    void adjustsKitingDirectionWhenFrontBlocked() {
        assertEquals(1, CombatController.adjustKitingDirectionForObstacle(0, true));
        assertEquals(2, CombatController.adjustKitingDirectionForObstacle(1, true));
        assertEquals(0, CombatController.adjustKitingDirectionForObstacle(0, false));
    }
}
