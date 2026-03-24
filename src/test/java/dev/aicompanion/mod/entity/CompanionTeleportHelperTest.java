package dev.aicompanion.mod.entity;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class CompanionTeleportHelperTest {
    @Test void shouldTeleportFarDistance() {
        assertTrue(CompanionTeleportHelper.shouldTeleport(60.0));
    }

    @Test void shouldNotTeleportCloseDistance() {
        assertFalse(CompanionTeleportHelper.shouldTeleport(10.0));
    }

    @Test void emergencyAtVeryFar() {
        assertTrue(CompanionTeleportHelper.shouldEmergencyTeleport(200.0));
    }

    @Test void clampReducesDistance() {
        assertEquals(50.0, CompanionTeleportHelper.clampDistance(100.0, 50.0));
    }

    @Test void distanceConstants() {
        assertTrue(CompanionTeleportHelper.emergencyDistance() > CompanionTeleportHelper.defaultMaxDistance());
    }
}
