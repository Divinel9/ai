package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.behavior.AutonomyLevel;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class DangerAnalyzerTest {
    private final DangerAnalyzer analyzer = new DangerAnalyzer();

    @Test
    void marksHostileLowHealthStateAsRecoveryNeeded() {
        CompanionPerceptionSnapshot snapshot = new CompanionPerceptionSnapshot(
            List.of(),
            List.of(),
            2,
            0,
            0,
            0,
            1,
            0,
            0,
            0,
            0,
            "clear",
            true,
            6.0F,
            20,
            4.0D,
            true,
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            BlockPos.ORIGIN
        );

        DangerAssessment assessment = this.analyzer.assess(snapshot);
        assertTrue(assessment.shouldRecover());
        assertTrue(assessment.immediateThreat());
        assertFalse(assessment.safeToExplore());
    }

    @Test
    void autonomyTickGateAllowsCloseSupportAfterThrottleWindow() {
        boolean skipped = AutonomousActivityController.shouldSkipTick(
            false,
            false,
            false,
            400L,
            0L,
            AutonomyLevel.CLOSE_SUPPORT
        );

        assertFalse(skipped);
    }

    @Test
    void autonomyTickGateAllowsFirstDecisionWithoutPreviousTimestamp() {
        assertFalse(AutonomousActivityController.shouldSkipTick(false, false, false, 20L, -1L, AutonomyLevel.BALANCED));
    }

    @Test
    void autonomyTickGateAllowsOwnerAbsentSafeAutonomyOutsideCloseSupport() {
        assertFalse(AutonomousActivityController.shouldSkipTick(true, false, false, 20L, -1L, AutonomyLevel.BALANCED));
        assertFalse(AutonomousActivityController.shouldSkipTick(true, false, false, 20L, -1L, AutonomyLevel.INDEPENDENT));
    }

    @Test
    void autonomyTickGateStillBlocksSafetyAndThrottleCases() {
        assertTrue(AutonomousActivityController.shouldSkipTick(true, false, false, 400L, 0L, AutonomyLevel.CLOSE_SUPPORT));
        assertTrue(AutonomousActivityController.shouldSkipTick(false, true, false, 400L, 0L, AutonomyLevel.BALANCED));
        assertTrue(AutonomousActivityController.shouldSkipTick(false, false, true, 400L, 0L, AutonomyLevel.BALANCED));
        assertTrue(AutonomousActivityController.shouldSkipTick(false, false, false, 150L, 0L, AutonomyLevel.BALANCED));
        assertTrue(AutonomousActivityController.shouldSkipTick(false, false, false, 100L, 0L, AutonomyLevel.INDEPENDENT));
    }
}
