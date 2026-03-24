package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class MobGroupDetectorTest {
    @Test
    void twoHostilesIsNotGroupDanger() {
        assertFalse(MobGroupDetector.isGroupDanger(2));
    }

    @Test
    void threeHostilesIsGroupDanger() {
        assertTrue(MobGroupDetector.isGroupDanger(3));
    }

    @Test
    void fiveHostilesIsAlsoGroupDanger() {
        assertTrue(MobGroupDetector.isGroupDanger(5));
    }
}
