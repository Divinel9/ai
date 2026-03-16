package dev.aicompanion.mod.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CompanionFollowOwnerGoalTest {
    @Test
    void emergencyTeleportTriggersForVeryLargeDistance() {
        assertTrue(CompanionFollowOwnerGoal.shouldAttemptEmergencyTeleport(196.0D, 0));
        assertTrue(CompanionFollowOwnerGoal.shouldAttemptEmergencyTeleport(400.0D, 5));
    }

    @Test
    void emergencyTeleportTriggersAfterRepeatedPathFailures() {
        assertTrue(CompanionFollowOwnerGoal.shouldAttemptEmergencyTeleport(64.0D, 30));
        assertTrue(CompanionFollowOwnerGoal.shouldAttemptEmergencyTeleport(81.0D, 45));
    }

    @Test
    void emergencyTeleportDoesNotTriggerForNormalFollowUpdates() {
        assertFalse(CompanionFollowOwnerGoal.shouldAttemptEmergencyTeleport(25.0D, 0));
        assertFalse(CompanionFollowOwnerGoal.shouldAttemptEmergencyTeleport(100.0D, 20));
    }
}
