package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.gather.StorageDecision;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ExplorationControllerProgressTest {
    @Test
    void treatsMeaningfulMovementAsExplorationProgress() {
        assertTrue(ExplorationController.hasExplorationProgress(4.0D));
        assertTrue(ExplorationController.hasExplorationProgress(9.0D));
        assertFalse(ExplorationController.hasExplorationProgress(1.0D));
    }

    @Test
    void retargetsEarlierWhenNavigationIsIdle() {
        assertTrue(ExplorationController.shouldRetargetAfterStall(40L, true));
        assertFalse(ExplorationController.shouldRetargetAfterStall(39L, true));
        assertTrue(ExplorationController.shouldRetargetAfterStall(100L, false));
        assertFalse(ExplorationController.shouldRetargetAfterStall(80L, false));
    }

    @Test
    void abortThresholdIsTighterForLeadMode() {
        assertFalse(ExplorationController.shouldAbortExplorationAfterFailures(1, true));
        assertTrue(ExplorationController.shouldAbortExplorationAfterFailures(2, true));
        assertFalse(ExplorationController.shouldAbortExplorationAfterFailures(2, false));
        assertTrue(ExplorationController.shouldAbortExplorationAfterFailures(3, false));
    }

    @Test
    void preservesOutstandingGatherAmountWhenExplorationChainsBackIntoGather() {
        assertEquals(3, ExplorationController.gatherResumeAmountForTest("coal", 3, "coal"));
        assertEquals(1, ExplorationController.gatherResumeAmountForTest("wood", 0, "wood"));
        assertEquals(1, ExplorationController.gatherResumeAmountForTest("coal", 3, "wood"));
    }


    @Test
    void preservesOnlyNonPendingStorageFollowersWhenGatherEscalationExplorationFails() {
        assertEquals(
            java.util.List.of("STORE_ITEMS_IN_CONTAINER@gather-followup"),
            ExplorationController.gatherEscalationFollowersToPreserveForTest(
                java.util.List.of("GATHER_RESOURCE@gather-resume", "STORE_ITEMS_IN_CONTAINER@gather-followup")
            )
        );
        assertEquals(
            java.util.List.of("DELIVER_ITEMS_TO_PLAYER@gather-followup"),
            ExplorationController.gatherEscalationFollowersToPreserveForTest(
                java.util.List.of("DELIVER_ITEMS_TO_PLAYER@gather-followup")
            )
        );
        assertTrue(ExplorationController.gatherEscalationFollowersToPreserveForTest(
            java.util.List.of("STORE_ITEMS_IN_CONTAINER@gather-followup-pending")
        ).isEmpty());
        assertTrue(ExplorationController.gatherEscalationFollowersToPreserveForTest(
            java.util.List.of("GATHER_RESOURCE@gather-resume")
        ).isEmpty());
    }

    @Test
    void refreshesPendingStorageFollowerWhenExplorationFindsBetterStorageContext() {
        assertEquals(
            java.util.List.of("GATHER_RESOURCE@gather-resume", "DELIVER_ITEMS_TO_PLAYER@gather-followup-pending"),
            ExplorationController.refreshPendingGatherStorageFollowersForTest(
                java.util.List.of("GATHER_RESOURCE@gather-resume", "STORE_ITEMS_IN_CONTAINER@gather-followup-pending"),
                StorageDecision.DELIVER_TO_OWNER,
                true
            )
        );
        assertEquals(
            java.util.List.of("GATHER_RESOURCE@gather-resume", "DELIVER_ITEMS_TO_PLAYER@gather-followup"),
            ExplorationController.refreshPendingGatherStorageFollowersForTest(
                java.util.List.of("GATHER_RESOURCE@gather-resume", "STORE_ITEMS_IN_CONTAINER@gather-followup-pending"),
                StorageDecision.DELIVER_TO_OWNER,
                false
            )
        );
        assertEquals(
            java.util.List.of("GATHER_RESOURCE@gather-resume"),
            ExplorationController.refreshPendingGatherStorageFollowersForTest(
                java.util.List.of("GATHER_RESOURCE@gather-resume", "STORE_ITEMS_IN_CONTAINER@gather-followup-pending"),
                StorageDecision.KEEP,
                true
            )
        );
    }

    @Test
    void mapsFoundResourceScoutingIntoGatherFollowUpTargets() {
        assertEquals("coal", ExplorationController.gatherFollowUpTargetForTest("coal", true));
        assertEquals("wood", ExplorationController.gatherFollowUpTargetForTest("forest", true));
        assertEquals("food", ExplorationController.gatherFollowUpTargetForTest("food", true));
        assertEquals("", ExplorationController.gatherFollowUpTargetForTest("cave", true));
        assertEquals("", ExplorationController.gatherFollowUpTargetForTest("coal", false));
    }
}
