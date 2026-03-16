package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class GatherControllerProgressTest {
    @Test
    void defaultsGatherAmountToOneWhenUnspecified() {
        assertEquals(1, GatherController.resolveRequestedAmount(0));
        assertEquals(1, GatherController.resolveRequestedAmount(-3));
        assertEquals(4, GatherController.resolveRequestedAmount(4));
    }

    @Test
    void completesOnlyAfterVerifiedMatchingCountReachesGoal() {
        assertFalse(GatherController.shouldCompleteGather(0, 0));
        assertTrue(GatherController.shouldCompleteGather(1, 0));
        assertFalse(GatherController.shouldCompleteGather(2, 3));
        assertTrue(GatherController.shouldCompleteGather(3, 3));
    }

    @Test
    void mapsPostGatherStorageDecisionIntoQueuedFollowUpAction() {
        assertEquals("DELIVER_ITEMS_TO_PLAYER", GatherController.postGatherFollowUpActionForTest(StorageDecision.DELIVER_TO_OWNER, false));
        assertEquals("STORE_ITEMS_IN_CONTAINER", GatherController.postGatherFollowUpActionForTest(StorageDecision.STORE_IN_NEARBY_CONTAINER, false));
        assertEquals("", GatherController.postGatherFollowUpActionForTest(StorageDecision.KEEP, false));
        assertEquals("", GatherController.postGatherFollowUpActionForTest(StorageDecision.DELIVER_TO_OWNER, true));
    }


    @Test
    void promotesPendingStorageFollowerIntoCommittedFollowUpAfterRealCarryAppears() {
        assertEquals(
            java.util.List.of("GATHER_RESOURCE@gather-resume", "DELIVER_ITEMS_TO_PLAYER@gather-followup"),
            GatherController.refreshedPendingPostGatherFollowerSpecsForTest(
                java.util.List.of("GATHER_RESOURCE@gather-resume", "DELIVER_ITEMS_TO_PLAYER@gather-followup-pending"),
                StorageDecision.DELIVER_TO_OWNER,
                false
            )
        );
        assertEquals(
            java.util.List.of("GATHER_RESOURCE@gather-resume", "STORE_ITEMS_IN_CONTAINER@gather-followup-pending"),
            GatherController.refreshedPendingPostGatherFollowerSpecsForTest(
                java.util.List.of("GATHER_RESOURCE@gather-resume", "STORE_ITEMS_IN_CONTAINER@gather-followup-pending"),
                StorageDecision.STORE_IN_NEARBY_CONTAINER,
                true
            )
        );
    }

    @Test
    void refreshesCommittedStorageFollowerWhenCarriedInventoryChangesStorageDecision() {
        assertEquals(
            java.util.List.of("GATHER_RESOURCE@gather-resume", "STORE_ITEMS_IN_CONTAINER@gather-followup"),
            GatherController.refreshedPendingPostGatherFollowerSpecsForTest(
                java.util.List.of("GATHER_RESOURCE@gather-resume", "DELIVER_ITEMS_TO_PLAYER@gather-followup"),
                StorageDecision.STORE_IN_NEARBY_CONTAINER,
                false
            )
        );
        assertEquals(
            java.util.List.of("GATHER_RESOURCE@gather-resume"),
            GatherController.refreshedPendingPostGatherFollowerSpecsForTest(
                java.util.List.of("GATHER_RESOURCE@gather-resume", "DELIVER_ITEMS_TO_PLAYER@gather-followup"),
                StorageDecision.KEEP,
                false
            )
        );
    }

    @Test
    void buildsExploreResumeStorageChainForEscalatedGather() {
        assertEquals(
            java.util.List.of("EXPLORE_AREA", "GATHER_RESOURCE", "DELIVER_ITEMS_TO_PLAYER"),
            GatherController.gatherExploreResumeChainActionsForTest("coal", 3, StorageDecision.DELIVER_TO_OWNER, false)
        );
        assertEquals(
            java.util.List.of("EXPLORE_AREA", "GATHER_RESOURCE", "STORE_ITEMS_IN_CONTAINER"),
            GatherController.gatherExploreResumeChainActionsForTest("wood", 2, StorageDecision.STORE_IN_NEARBY_CONTAINER, true)
        );
        assertEquals(
            java.util.List.of("EXPLORE_AREA", "GATHER_RESOURCE"),
            GatherController.gatherExploreResumeChainActionsForTest("wood", 2, StorageDecision.KEEP, true)
        );
    }

    @Test
    void refreshesQueuedStorageWhenVerifiedGatherCarrySignalsGrow() {
        assertFalse(GatherController.shouldRefreshQueuedStorageOnVerifiedGatherCarryGain(3, 3, 8, 8));
        assertFalse(GatherController.shouldRefreshQueuedStorageOnVerifiedGatherCarryGain(4, 2, 9, 8));
        assertTrue(GatherController.shouldRefreshQueuedStorageOnVerifiedGatherCarryGain(2, 3, 8, 8));
        assertTrue(GatherController.shouldRefreshQueuedStorageOnVerifiedGatherCarryGain(2, 2, 8, 9));
    }

    @Test
    void derivesGatherSpecificOutcomeKinds() {
        assertEquals("resource_collected", GatherController.gatherOutcomeKind(true, "Collected 4 coal after requesting 3"));
        assertEquals("inventory_full_preserving_budget", GatherController.gatherOutcomeKind(false, "Paused gathering coal because carried storage was full of rarer items"));
        assertEquals("target_not_found", GatherController.gatherOutcomeKind(false, "No matching gather target remained nearby before collecting 3 coal"));
        assertEquals("gather_failed", GatherController.gatherOutcomeKind(false, "Unexpected gather stop"));
    }

    @Test
    void summarizesVerifiedPartialGatherFailureTruthfully() {
        assertEquals(
            "Partially collected 2 coal before stopping short of 3: No matching gather target remained nearby before collecting 3 coal",
            GatherController.summarizePartialGatherFailure("coal", 2, 3, "No matching gather target remained nearby before collecting 3 coal")
        );
        assertEquals(
            "Paused gathering coal because carried storage was full of rarer items",
            GatherController.summarizePartialGatherFailure("coal", 0, 3, "Paused gathering coal because carried storage was full of rarer items")
        );
    }

    @Test
    void mapsGatherQueriesToRelevantPoiKinds() {
        assertEquals(java.util.List.of("farm"), GatherController.gatherPoiKindsForQueryForTest("food"));
        assertEquals(java.util.List.of("workstation", "container"), GatherController.gatherPoiKindsForQueryForTest("utility"));
        assertEquals(java.util.List.of("hazard_edge"), GatherController.gatherPoiKindsForQueryForTest("coal"));
        assertEquals(java.util.List.of(), GatherController.gatherPoiKindsForQueryForTest("wood"));
    }

    @Test
    void mapsGatherQueriesIntoExplorationHandoffTargets() {
        assertEquals("forest", GatherController.explorationSearchTargetForTest("wood"));
        assertEquals("coal", GatherController.explorationSearchTargetForTest("coal"));
        assertEquals("food", GatherController.explorationSearchTargetForTest("food"));
        assertEquals("", GatherController.explorationSearchTargetForTest("wheat"));
    }

    @Test
    void escalatesGatherIntoExplorationAfterRepeatedMissesForSupportedQueries() {
        assertFalse(GatherController.shouldHandOffGatherToExplorationForTest("coal", 19));
        assertTrue(GatherController.shouldHandOffGatherToExplorationForTest("coal", 20));
        assertTrue(GatherController.shouldHandOffGatherToExplorationForTest("wood", 20));
        assertFalse(GatherController.shouldHandOffGatherToExplorationForTest("wheat", 20));
    }

    @Test
    void approachesDistantSearchAnchorBeforeConsideringAnchorReached() {
        assertTrue(GatherController.shouldApproachSearchAnchorForTest(9.0D));
        assertFalse(GatherController.shouldApproachSearchAnchorForTest(6.25D));
        assertFalse(GatherController.shouldApproachSearchAnchorForTest(4.0D));
    }

    @Test
    void retargetsAfterSearchStallWithIdleSensitiveThresholds() {
        assertFalse(GatherController.shouldRetargetAfterSearchStallForTest(39L, true));
        assertTrue(GatherController.shouldRetargetAfterSearchStallForTest(40L, true));
        assertFalse(GatherController.shouldRetargetAfterSearchStallForTest(99L, false));
        assertTrue(GatherController.shouldRetargetAfterSearchStallForTest(100L, false));
    }

    @Test
    void prioritizesNearbyLocalFrontierCandidates() {
        var origin = new net.minecraft.util.math.BlockPos(0, 64, 0);
        var ordered = GatherController.gatherFrontierCandidatesForTest(
            "coal",
            java.util.List.of(
                new net.minecraft.util.math.BlockPos(2, 64, 0),
                new net.minecraft.util.math.BlockPos(1, 65, 0),
                new net.minecraft.util.math.BlockPos(1, 64, 0),
                new net.minecraft.util.math.BlockPos(2, 65, 0)
            ),
            origin
        );

        assertEquals(new net.minecraft.util.math.BlockPos(1, 64, 0), ordered.getFirst());
        assertEquals(new net.minecraft.util.math.BlockPos(1, 65, 0), ordered.get(1));
    }

    @Test
    void keepsBlockedLocalCandidateOnlyForShortCooldown() {
        assertTrue(GatherController.shouldKeepBlockedLocalCandidateForTest(100L, 150L));
        assertTrue(GatherController.shouldKeepBlockedLocalCandidateForTest(100L, 180L));
        assertFalse(GatherController.shouldKeepBlockedLocalCandidateForTest(100L, 181L));
    }

    @Test
    void requeuesBlockedLocalCandidateOnlyAfterMeaningfulReposition() {
        assertFalse(GatherController.shouldRequeueBlockedLocalCandidateForTest(
            new net.minecraft.util.math.BlockPos(0, 64, 0),
            new net.minecraft.util.math.BlockPos(1, 64, 0)
        ));
        assertTrue(GatherController.shouldRequeueBlockedLocalCandidateForTest(
            new net.minecraft.util.math.BlockPos(0, 64, 0),
            new net.minecraft.util.math.BlockPos(2, 64, 0)
        ));
    }

    @Test
    void mergesFreshFrontierAheadOfReopenedCandidates() {
        var merged = GatherController.mergeFrontierCandidatesForTest(
            java.util.List.of(
                new net.minecraft.util.math.BlockPos(1, 64, 0),
                new net.minecraft.util.math.BlockPos(1, 65, 0)
            ),
            java.util.List.of(
                new net.minecraft.util.math.BlockPos(2, 64, 0),
                new net.minecraft.util.math.BlockPos(1, 64, 0)
            )
        );

        assertEquals(new net.minecraft.util.math.BlockPos(1, 64, 0), merged.getFirst());
        assertEquals(new net.minecraft.util.math.BlockPos(1, 65, 0), merged.get(1));
        assertEquals(new net.minecraft.util.math.BlockPos(2, 64, 0), merged.get(2));
    }

    @Test
    void attemptsTinyLocalRepositionOnlyForNearbyStalledCandidates() {
        assertTrue(GatherController.shouldAttemptLocalFrontierRepositionForTest(16.0D, 20L, 10L, true));
        assertFalse(GatherController.shouldAttemptLocalFrontierRepositionForTest(16.0D, 20L, 10L, false));
        assertFalse(GatherController.shouldAttemptLocalFrontierRepositionForTest(25.0D, 20L, 10L, true));
        assertFalse(GatherController.shouldAttemptLocalFrontierRepositionForTest(16.0D, 19L, 10L, true));
        assertFalse(GatherController.shouldAttemptLocalFrontierRepositionForTest(16.0D, 20L, 9L, true));
    }


    @Test
    void prefersVerticalLocalRepositionOnlyForShortHeightDifferences() {
        assertTrue(GatherController.shouldPreferVerticalLocalRepositionForTest(64, 65));
        assertTrue(GatherController.shouldPreferVerticalLocalRepositionForTest(64, 63));
        assertFalse(GatherController.shouldPreferVerticalLocalRepositionForTest(64, 64));
        assertFalse(GatherController.shouldPreferVerticalLocalRepositionForTest(64, 66));
        assertFalse(GatherController.shouldPreferVerticalLocalRepositionForTest(64, 62));
    }


    @Test
    void biasesUpwardAndDownwardVerticalRecoveryDifferently() {
        assertTrue(GatherController.verticalLocalRepositionBiasForTest(64, 65, 65)
            > GatherController.verticalLocalRepositionBiasForTest(64, 65, 64));
        assertTrue(GatherController.verticalLocalRepositionBiasForTest(64, 63, 63)
            > GatherController.verticalLocalRepositionBiasForTest(64, 63, 64));
        assertEquals(0.0D, GatherController.verticalLocalRepositionBiasForTest(64, 64, 64));
        assertEquals(0.0D, GatherController.verticalLocalRepositionBiasForTest(64, 66, 65));
    }


    @Test
    void coolsRecentlyFailedVerticalRetryStyleBeforeReusingIt() {
        int upward = GatherController.verticalRetryStyleCodeForTest(64, 65, 65);
        int downward = GatherController.verticalRetryStyleCodeForTest(64, 63, 63);
        int bodyAwkward = GatherController.verticalRetryFailureCauseCodeForTest(false);
        int pathObstructed = GatherController.verticalRetryFailureCauseCodeForTest(true);
        int highSide = GatherController.verticalRetryEdgeSideCodeForTest(64, 65, 65);
        int lowSide = GatherController.verticalRetryEdgeSideCodeForTest(64, 65, 64);

        assertTrue(GatherController.verticalRetryStyleCooldownPenaltyForTest(upward, upward, bodyAwkward, bodyAwkward, highSide, highSide, 10L) < 0.0D);
        assertEquals(0.0D, GatherController.verticalRetryStyleCooldownPenaltyForTest(upward, upward, bodyAwkward, pathObstructed, highSide, highSide, 10L));
        assertEquals(0.0D, GatherController.verticalRetryStyleCooldownPenaltyForTest(upward, upward, bodyAwkward, bodyAwkward, highSide, lowSide, 10L));
        assertEquals(0.0D, GatherController.verticalRetryStyleCooldownPenaltyForTest(upward, downward, bodyAwkward, bodyAwkward, highSide, highSide, 10L));
        assertEquals(0.0D, GatherController.verticalRetryStyleCooldownPenaltyForTest(upward, upward, bodyAwkward, bodyAwkward, highSide, highSide, 41L));
        assertEquals(0.0D, GatherController.verticalRetryStyleCooldownPenaltyForTest(0, upward, bodyAwkward, bodyAwkward, highSide, highSide, 10L));
    }


    @Test
    void prefersRecentlyVerifiedHarvestEdgeNeighborhood() {
        int highSide = GatherController.verticalRetryEdgeSideCodeForTest(64, 65, 65);
        int lowSide = GatherController.verticalRetryEdgeSideCodeForTest(64, 65, 64);

        assertTrue(GatherController.recentHarvestEdgeNeighborhoodBiasForTest(highSide, highSide, 0, 10L) > 0.0D);
        assertTrue(GatherController.recentHarvestEdgeNeighborhoodBiasForTest(highSide, highSide, 0, 10L)
            > GatherController.recentHarvestEdgeNeighborhoodBiasForTest(highSide, highSide, 2, 10L));
        assertEquals(0.0D, GatherController.recentHarvestEdgeNeighborhoodBiasForTest(highSide, lowSide, 0, 10L));
        assertEquals(0.0D, GatherController.recentHarvestEdgeNeighborhoodBiasForTest(highSide, highSide, 3, 10L));
        assertEquals(0.0D, GatherController.recentHarvestEdgeNeighborhoodBiasForTest(highSide, highSide, 0, 41L));
        assertEquals(0.0D, GatherController.recentHarvestEdgeNeighborhoodBiasForTest(0, highSide, 0, 10L));
    }


    @Test
    void restoresRecentHarvestEdgeConfidenceWhenRealProgressReturns() {
        assertEquals(2, GatherController.adjustRecentHarvestEdgeFailureCountOnProgressForTest(3, 4.0D, 1));
        assertEquals(1, GatherController.adjustRecentHarvestEdgeFailureCountOnProgressForTest(3, 9.0D, 1));
        assertEquals(0, GatherController.adjustRecentHarvestEdgeFailureCountOnProgressForTest(1, 4.0D, 2));
        assertEquals(0, GatherController.adjustRecentHarvestEdgeFailureCountOnProgressForTest(0, 9.0D, 2));
    }


    @Test
    void addsFaceQualityBonusToRecentEdgeConfidenceRestore() {
        assertEquals(0, GatherController.faceQualityRecoveryBonusForTest(0));
        assertEquals(0, GatherController.faceQualityRecoveryBonusForTest(1));
        assertEquals(1, GatherController.faceQualityRecoveryBonusForTest(2));
        assertEquals(1, GatherController.faceQualityRecoveryBonusForTest(3));
    }

    @Test
    void restoresAlternateHorizontalFaceConfidenceWhenRealProgressReturns() {
        assertEquals(2, GatherController.adjustAlternateHorizontalFaceFailureCountOnProgressForTest(3, 4.0D, 1, false, 0, 0));
        assertEquals(0, GatherController.adjustAlternateHorizontalFaceFailureCountOnProgressForTest(3, 9.0D, 1, true, 1, 1));
        assertEquals(0, GatherController.adjustAlternateHorizontalFaceFailureCountOnProgressForTest(1, 4.0D, 2, false, 2, 1));
        assertEquals(0, GatherController.adjustAlternateHorizontalFaceFailureCountOnProgressForTest(0, 9.0D, 2, true, 2, 2));
    }

    @Test
    void addsSameDirectionFaceQualityBonusToAlternateConfidenceRestore() {
        assertEquals(0, GatherController.sameDirectionFaceQualityRecoveryBonusForTest(false));
        assertEquals(1, GatherController.sameDirectionFaceQualityRecoveryBonusForTest(true));
    }

    @Test
    void addsSameDirectionStandOptionBonusToAlternateConfidenceRestore() {
        assertEquals(0, GatherController.sameDirectionStandOptionRecoveryBonusForTest(0));
        assertEquals(0, GatherController.sameDirectionStandOptionRecoveryBonusForTest(1));
        assertEquals(1, GatherController.sameDirectionStandOptionRecoveryBonusForTest(2));
        assertEquals(1, GatherController.sameDirectionStandOptionRecoveryBonusForTest(3));
    }

    @Test
    void addsSameDirectionHeightBandBonusToAlternateConfidenceRestore() {
        assertEquals(0, GatherController.sameDirectionHeightBandRecoveryBonusForTest(0));
        assertEquals(1, GatherController.sameDirectionHeightBandRecoveryBonusForTest(1));
        assertEquals(1, GatherController.sameDirectionHeightBandRecoveryBonusForTest(2));
    }

    @Test
    void requiresShortWindowStabilityForHeightBandBonus() {
        assertEquals(0, GatherController.sameDirectionHeightBandStabilityBonusForTest(0, 1L));
        assertEquals(0, GatherController.sameDirectionHeightBandStabilityBonusForTest(1, 1L));
        assertEquals(1, GatherController.sameDirectionHeightBandStabilityBonusForTest(2, 1L));
        assertEquals(0, GatherController.sameDirectionHeightBandStabilityBonusForTest(2, 6L));
    }

    @Test
    void prefersOwnerCoherentLocalContinuationWhenCandidatesAreOtherwiseStable() {
        int east = GatherController.horizontalFaceDirectionCodeForTest(1, 0);
        int west = GatherController.horizontalFaceDirectionCodeForTest(-1, 0);

        assertTrue(GatherController.ownerCoherentLocalContinuationBiasForTest(east, east) > 0.0D);
        assertEquals(0.0D, GatherController.ownerCoherentLocalContinuationBiasForTest(west, east));
        assertEquals(0.0D, GatherController.ownerCoherentLocalContinuationBiasForTest(0, east));
        assertEquals(0.0D, GatherController.ownerCoherentLocalContinuationBiasForTest(east, 0));
    }

    @Test
    void prefersAnchorCoherentLocalContinuationWhenCandidatesAreOtherwiseStable() {
        int east = GatherController.horizontalFaceDirectionCodeForTest(1, 0);
        int west = GatherController.horizontalFaceDirectionCodeForTest(-1, 0);

        assertTrue(GatherController.anchorCoherentLocalContinuationBiasForTest(east, east) > 0.0D);
        assertEquals(0.0D, GatherController.anchorCoherentLocalContinuationBiasForTest(west, east));
        assertEquals(0.0D, GatherController.anchorCoherentLocalContinuationBiasForTest(0, east));
        assertEquals(0.0D, GatherController.anchorCoherentLocalContinuationBiasForTest(east, 0));
    }

    @Test
    void prefersAnchorOwnerAndStableHeightBandFreshAlternateFaceOverWeakerAlternatives() {
        int east = GatherController.horizontalFaceDirectionCodeForTest(1, 0);
        int west = GatherController.horizontalFaceDirectionCodeForTest(-1, 0);
        int high = 1;
        int low = 2;

        double anchorOwnerAndStable = GatherController.anchorAwareAlternateFacePriorityBiasForTest(true, east, east, west, east, east, east, high, high, 2, 2, 1, 1L, 1L, 3, 1, 0, 1L, 10L, 10L, 0);
        double anchorOwnerPoorProgress = GatherController.anchorAwareAlternateFacePriorityBiasForTest(true, east, east, west, east, east, west, high, high, 2, 2, 1, 1L, 1L, 3, 1, 0, 1L, 10L, 10L, 0);
        double anchorOwnerPoorStand = GatherController.anchorAwareAlternateFacePriorityBiasForTest(true, east, east, west, east, east, east, high, high, 2, 0, 0, 1L, 1L, 3, 1, 0, 1L, 10L, 10L, 0);
        double anchorOwnerUnstable = GatherController.anchorAwareAlternateFacePriorityBiasForTest(true, east, east, west, east, east, east, high, high, 1, 2, 1, 1L, 1L, 3, 1, 0, 1L, 10L, 10L, 0);
        double anchorOnlyStable = GatherController.anchorAwareAlternateFacePriorityBiasForTest(true, east, east, west, east, west, east, high, high, 2, 2, 1, 1L, 1L, 3, 1, 0, 1L, 10L, 10L, 0);
        double ownerOnlyStable = GatherController.anchorAwareAlternateFacePriorityBiasForTest(true, east, east, west, west, east, east, high, high, 2, 2, 1, 1L, 1L, 3, 1, 0, 1L, 10L, 10L, 0);
        double opposed = GatherController.anchorAwareAlternateFacePriorityBiasForTest(true, east, east, west, west, west, west, high, low, 2, 0, 0, 1L, 1L, 3, 1, 0, 1L, 10L, 10L, 0);

        assertTrue(anchorOwnerAndStable > anchorOwnerPoorProgress);
        assertTrue(anchorOwnerAndStable > anchorOwnerPoorStand);
        assertTrue(anchorOwnerAndStable > anchorOwnerUnstable);
        assertTrue(anchorOwnerAndStable > anchorOnlyStable);
        assertTrue(anchorOnlyStable > ownerOnlyStable);
        assertTrue(ownerOnlyStable > opposed);
        assertTrue(anchorOwnerAndStable > 0.0D);
        assertTrue(opposed < 0.0D);
        assertEquals(0.0D, GatherController.anchorAwareAlternateFacePriorityBiasForTest(false, east, east, west, east, east, east, high, high, 2, 2, 1, 1L, 1L, 3, 1, 0, 1L, 10L, 10L, 0));
        assertEquals(0.0D, GatherController.anchorAwareAlternateFacePriorityBiasForTest(true, east, east, west, 0, east, east, high, high, 2, 2, 1, 1L, 1L, 3, 1, 0, 1L, 10L, 10L, 0));
    }


    @Test
    void decaysRecentLocalProgressDirectionBiasWithAge() {
        assertEquals(0.01875D, GatherController.recentLocalProgressDirectionBiasForTest(1L));
        assertEquals(0.015D, GatherController.recentLocalProgressDirectionBiasForTest(4L));
        assertEquals(0.01125D, GatherController.recentLocalProgressDirectionBiasForTest(7L));
        assertEquals(0.0075D, GatherController.recentLocalProgressDirectionBiasForTest(10L));
        assertEquals(0.005D, GatherController.recentLocalProgressDirectionBiasForTest(12L));
        assertEquals(0.0D, GatherController.recentLocalProgressDirectionBiasForTest(13L));
        assertEquals(0.0D, GatherController.recentLocalProgressDirectionBiasForTest(-1L));
    }


    @Test
    void refreshesRecentLocalProgressAgeOnVerifiedSameFaceHarvest() {
        assertEquals(2L, GatherController.refreshRecentLocalProgressTicksAgoForTest(10L, true, 1, 1, 0));
        assertEquals(1L, GatherController.refreshRecentLocalProgressTicksAgoForTest(10L, true, 2, 1, 0));
        assertEquals(0L, GatherController.refreshRecentLocalProgressTicksAgoForTest(10L, true, 3, 1, 0));
        assertEquals(1L, GatherController.refreshRecentLocalProgressTicksAgoForTest(10L, true, 1, 2, 0));
        assertEquals(0L, GatherController.refreshRecentLocalProgressTicksAgoForTest(10L, true, 1, 3, 0));
        assertEquals(1L, GatherController.refreshRecentLocalProgressTicksAgoForTest(10L, true, 1, 1, 2));
        assertEquals(0L, GatherController.refreshRecentLocalProgressTicksAgoForTest(10L, true, 1, 1, 4));
        assertEquals(0L, GatherController.refreshRecentLocalProgressTicksAgoForTest(-1L, true, 3, 1, 0));
        assertEquals(10L, GatherController.refreshRecentLocalProgressTicksAgoForTest(10L, false, 3, 1, 4));
    }

    @Test
    void prefersRecentlyReopenedSideFacesOverStaleTopOnlyRecovery() {
        int east = GatherController.horizontalFaceDirectionCodeForTest(1, 0);
        int west = GatherController.horizontalFaceDirectionCodeForTest(-1, 0);

        assertTrue(GatherController.recentHorizontalFaceReopenBiasForTest(true, east, east, 10L) > 0.0D);
        assertEquals(0.0D, GatherController.recentHorizontalFaceReopenBiasForTest(true, west, east, 10L));
        assertEquals(0.0D, GatherController.recentHorizontalFaceReopenBiasForTest(false, east, east, 10L));
        assertEquals(0.0D, GatherController.recentHorizontalFaceReopenBiasForTest(true, 0, east, 10L));
        assertEquals(0.0D, GatherController.recentHorizontalFaceReopenBiasForTest(true, east, east, 41L));
        assertEquals(0.0D, GatherController.recentHorizontalFaceReopenBiasForTest(true, east, east, GatherController.burnedRecentHorizontalFaceReopenAgeForTest()));
    }

    @Test
    void coolsOnlyFailedHorizontalFaceDirectionOnSameTarget() {
        int east = GatherController.horizontalFaceDirectionCodeForTest(1, 0);
        int west = GatherController.horizontalFaceDirectionCodeForTest(-1, 0);

        assertTrue(GatherController.failedHorizontalFaceDirectionPenaltyForTest(true, east, east, 10L) < 0.0D);
        assertEquals(0.0D, GatherController.failedHorizontalFaceDirectionPenaltyForTest(true, west, east, 10L));
        assertEquals(0.0D, GatherController.failedHorizontalFaceDirectionPenaltyForTest(false, east, east, 10L));
        assertEquals(0.0D, GatherController.failedHorizontalFaceDirectionPenaltyForTest(true, 0, east, 10L));
        assertEquals(0.0D, GatherController.failedHorizontalFaceDirectionPenaltyForTest(true, east, east, 41L));
    }

    @Test
    void prefersFreshlyReopenedAlternateFaceOverCooledFailedFace() {
        int east = GatherController.horizontalFaceDirectionCodeForTest(1, 0);
        int west = GatherController.horizontalFaceDirectionCodeForTest(-1, 0);

        assertTrue(GatherController.alternateReopenedFacePriorityBiasForTest(true, true, west, west, east, 10L, 10L, 0) > 0.0D);
        assertTrue(GatherController.alternateReopenedFacePriorityBiasForTest(true, true, west, west, east, 10L, 10L, 0)
            > GatherController.alternateReopenedFacePriorityBiasForTest(true, true, west, west, east, 10L, 10L, 2));
        assertEquals(0.0D, GatherController.alternateReopenedFacePriorityBiasForTest(true, true, west, west, east, 10L, 10L, 3));
        assertEquals(0.0D, GatherController.alternateReopenedFacePriorityBiasForTest(true, true, east, west, east, 10L, 10L, 0));
        assertEquals(0.0D, GatherController.alternateReopenedFacePriorityBiasForTest(true, false, west, west, east, 10L, 10L, 0));
        assertEquals(0.0D, GatherController.alternateReopenedFacePriorityBiasForTest(false, true, west, west, east, 10L, 10L, 0));
        assertEquals(0.0D, GatherController.alternateReopenedFacePriorityBiasForTest(true, true, west, west, east, 41L, 10L, 0));
        assertEquals(0.0D, GatherController.alternateReopenedFacePriorityBiasForTest(true, true, west, west, east, 10L, 41L, 0));
    }
}


