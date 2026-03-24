package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.behavior.AggressionLevel;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.ai.CompanionBrain;
import dev.aicompanion.mod.observation.ObservationReportHandler;
import org.junit.jupiter.api.Test;

final class CombatPhase10Test {
    @Test
    void aggressiveStyleUsesShorterCloseRepositionCooldown() {
        assertTrue(
            CombatController.closeRepositionCooldownTicksForTest(AggressionLevel.AGGRESSIVE)
                < CombatController.closeRepositionCooldownTicksForTest(AggressionLevel.BALANCED)
        );
        assertTrue(
            CombatController.shouldAttemptCloseRangeRepositionForAggressionTest(5.0D, false, 4, 6L, AggressionLevel.AGGRESSIVE)
        );
        assertTrue(
            !CombatController.shouldAttemptCloseRangeRepositionForAggressionTest(5.0D, false, 4, 6L, AggressionLevel.DEFENSIVE)
        );
    }

    @Test
    void lowAggressionRetreatThresholdStillTriggersBelowFortyPercent() {
        assertTrue(CombatController.shouldRetreatForTest(0.40F, 0, 20.0F, 0.0D, 0.8D, AggressionLevel.DEFENSIVE));
        assertTrue(!CombatController.shouldRetreatForTest(0.41F, 0, 20.0F, 0.0D, 0.8D, AggressionLevel.DEFENSIVE));
    }

    @Test
    void combatToObserveTransitionResetsObservationTimer() {
        ObservationReportHandler handler = new ObservationReportHandler();
        handler.resetAutonomousReportTimer();

        assertTrue(ObservationReportHandler.shouldResetAutonomousReportTimer(
            CompanionDirective.COMBAT_SUPPORT,
            CompanionDirective.OBSERVE_WORLD
        ));
        assertEquals(0, handler.ticksSinceLastReportForTest());
        assertTrue(CompanionBrain.shouldSuppressAutonomousObserveReportForTest(80L, 100L));
        assertTrue(!CompanionBrain.shouldSuppressAutonomousObserveReportForTest(100L, 100L));
    }

    @Test
    void clearTrackingRemovesStaleLootAndCombatState() {
        CombatController controller = new CombatController();
        controller.seedTransientCombatStateForTest();

        controller.clearTrackingForTest();

        assertTrue(controller.hasNoTransientCombatStateForTest());
    }

    @Test
    void stopThenReenterCombatStartsWithoutLeakedState() {
        CombatController controller = new CombatController();
        controller.seedTransientCombatStateForTest();
        controller.clearTrackingForTest();
        controller.seedTransientCombatStateForTest();

        assertTrue(!controller.hasNoTransientCombatStateForTest());
        controller.clearTrackingForTest();
        assertTrue(controller.hasNoTransientCombatStateForTest());
    }
}
