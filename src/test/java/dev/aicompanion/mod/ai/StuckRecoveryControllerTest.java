package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class StuckRecoveryControllerTest {
    @Test
    void summaryCodeUsesMoveJumpAndTeleportPhases() {
        assertTrue(StuckRecoveryController.summaryCodeForTest(20, false).contains("follow_recovery:move:stationary=20"));
        assertTrue(StuckRecoveryController.summaryCodeForTest(35, false).contains("follow_recovery:jump:stationary=35"));
        assertTrue(StuckRecoveryController.summaryCodeForTest(80, true).contains("follow_recovery:teleport:stationary=80"));
    }
}
