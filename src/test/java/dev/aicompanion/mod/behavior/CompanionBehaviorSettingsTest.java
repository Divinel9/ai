package dev.aicompanion.mod.behavior;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class CompanionBehaviorSettingsTest {
    @Test
    void defaultsToIndependentObservationInsteadOfFollowing() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();

        assertEquals(CompanionDirective.OBSERVE_WORLD, settings.getCurrentDirective());
        assertEquals(AutonomyLevel.INDEPENDENT, settings.getAutonomy());
        assertEquals(CompanionDirective.OBSERVE_WORLD, settings.getPreferredIdleDirective());
    }

    @Test
    void keepsOnlyRecentDecisionHistoryEntries() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        for (int i = 0; i < 10; i++) {
            settings.pushDecisionHistory("decision-" + i);
        }

        assertEquals(8, settings.getDecisionHistory().size());
        assertEquals("decision-2", settings.getDecisionHistory().getFirst());
        assertEquals("decision-9", settings.getDecisionHistory().getLast());
    }

    @Test
    void replacesDecisionHistoryFromSnapshot() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setDecisionHistory(List.of("a", "b", "c"));

        assertEquals(List.of("a", "b", "c"), settings.getDecisionHistory());
    }

    @Test
    void storesLastWorkCycleSummary() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setLastWorkCycleSummary("farm:harvested:wheat");

        assertEquals("farm:harvested:wheat", settings.getLastWorkCycleSummary());
    }

    @Test
    void storesLastAutonomousDecisionReason() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setLastAutonomousDecisionReason("danger high + owner low health");

        assertEquals("danger high + owner low health", settings.getLastAutonomousDecisionReason());
    }

    @Test
    void storesLastAutonomousDecisionComparison() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setLastAutonomousDecisionComparison("picked explore-cave over gather-wood");

        assertEquals("picked explore-cave over gather-wood", settings.getLastAutonomousDecisionComparison());
    }

    @Test
    void storesLastAutonomousCandidateSummary() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setLastAutonomousCandidateSummary("explore-cave=4.25 | gather-wood=3.10 | observe=2.00");

        assertEquals("explore-cave=4.25 | gather-wood=3.10 | observe=2.00", settings.getLastAutonomousCandidateSummary());
    }

    @Test
    void storesRequestedCombatTarget() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setRequestedCombatTarget("slime");

        assertEquals("slime", settings.getRequestedCombatTarget());
    }

    @Test
    void storesRequestedRecoveryMode() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setRequestedRecoveryMode("retreat");

        assertEquals("retreat", settings.getRequestedRecoveryMode());
    }

    @Test
    void storesRequestedCombatScope() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setRequestedCombatNearbyOnly(true);

        assertTrue(settings.isRequestedCombatNearbyOnly());
    }

    @Test
    void storesStandbyMode() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setStandbyMode(true);

        assertEquals(true, settings.isStandbyMode());
    }

    @Test
    void storesVoiceReplyFlags() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setVoiceRepliesEnabled(false);
        settings.setSubtitleRepliesEnabled(false);

        assertEquals(false, settings.isVoiceRepliesEnabled());
        assertEquals(false, settings.isSubtitleRepliesEnabled());
    }

    @Test
    void storesLeadModeFlag() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setRequestedLeadMode(true);

        assertTrue(settings.isRequestedLeadMode());
    }

    @Test
    void capturesRuntimeInventoryBaselineOnlyOncePerTask() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.beginRuntimeTask("task-baseline", "GATHER_RESOURCE");

        settings.captureRuntimeInventoryBaseline("2xcoal");
        settings.captureRuntimeInventoryBaseline("5xoak_log");

        assertEquals("2xcoal", settings.getActiveRuntimeInventoryBaselineSummary());
        settings.setActiveRuntimeDestinationBaselineSummary("1xoak_log");
        assertEquals("1xoak_log", settings.getActiveRuntimeDestinationBaselineSummary());
        settings.setLastRuntimeInventoryDeltaSummary("net=3");
        settings.setLastRuntimeDestinationDeltaSummary("owner: net=3");
        assertEquals("net=3", settings.getLastRuntimeInventoryDeltaSummary());
        assertEquals("owner: net=3", settings.getLastRuntimeDestinationDeltaSummary());

        settings.clearLastRuntimeResult();
        assertEquals("", settings.getActiveRuntimeInventoryBaselineSummary());
        assertEquals("", settings.getActiveRuntimeDestinationBaselineSummary());
    }

    @Test
    void storesTypedRuntimeTaskResult() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.beginRuntimeTask("task-typed", "BUILD_STRUCTURE");
        settings.recordRuntimeActionResultForActiveTask(true, "verified");

        RuntimeTaskResult result = settings.getLastRuntimeResult().orElseThrow();
        assertEquals("task-typed", result.taskId());
        assertEquals("BUILD_STRUCTURE", result.actionId());
        assertTrue(result.success());
        assertEquals("verified", result.detail());
        assertTrue(settings.hasTerminalRuntimeResultFor("task-typed", "BUILD_STRUCTURE"));

        settings.clearLastRuntimeResult();

        assertTrue(settings.getLastRuntimeResult().isEmpty());
        assertFalse(settings.hasTerminalRuntimeResultFor("task-typed", "BUILD_STRUCTURE"));
    }

    @Test
    void keepsLatestVerifiedRuntimeResultAfterActiveResultClears() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.beginRuntimeTask("task-latest", "OPEN_VILLAGER_TRADE");
        settings.recordRuntimeActionResultForActiveTask(false, "no nearby merchant");

        settings.clearLastRuntimeResult();

        RuntimeTaskResult latest = settings.getLatestVerifiedRuntimeResult().orElseThrow();
        assertEquals("task-latest", latest.taskId());
        assertEquals("OPEN_VILLAGER_TRADE", latest.actionId());
        assertFalse(latest.success());
        assertEquals("no nearby merchant", latest.detail());
        assertEquals("failed", latest.outcomeKind());
        assertEquals(-1L, latest.recordedAtTick());
        assertTrue(settings.getLastRuntimeResult().isEmpty());
    }

    @Test
    void derivesRuntimeActionMetadataFromActionId() {
        RuntimeTaskResult result = new RuntimeTaskResult("task", "OPEN_VILLAGER_TRADE", true, "offers visible");

        assertEquals("trade", result.actionFamily());
        assertEquals("check villager trades", result.actionLabel());
    }

    @Test
    void storesExplicitRuntimeOutcomeKindAndTick() {
        RuntimeTaskResult result = new RuntimeTaskResult("task", "BUILD_STRUCTURE", true, "verified", "completed", 480L);

        assertEquals("completed", result.outcomeKind());
        assertEquals(480L, result.recordedAtTick());
    }

    @Test
    void storesExplicitRuntimeOutcomeKindThroughActiveRecordHelper() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.beginRuntimeTask("task-combat", "COMBAT_SUPPORT");
        settings.recordRuntimeActionResultForActiveTask(false, "Could not reach combat target skeleton", "target_unreachable", 320L);

        RuntimeTaskResult result = settings.getLastRuntimeResult().orElseThrow();
        assertEquals("target_unreachable", result.outcomeKind());
        assertEquals(320L, result.recordedAtTick());
    }

    @Test
    void storesBuildSpecificOutcomeKindThroughActiveRecordHelper() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.beginRuntimeTask("task-build", "BUILD_STRUCTURE");
        settings.recordRuntimeActionResultForActiveTask(false, "Stopped build because placement did not verify at 1,64,1", "placement_unverified", 640L);

        RuntimeTaskResult result = settings.getLastRuntimeResult().orElseThrow();
        assertEquals("placement_unverified", result.outcomeKind());
        assertEquals(640L, result.recordedAtTick());
    }

    @Test
    void storesGatherSpecificOutcomeKindThroughActiveRecordHelper() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.beginRuntimeTask("task-gather", "GATHER_RESOURCE");
        settings.recordRuntimeActionResultForActiveTask(false, "No matching gather target remained nearby before collecting 3 coal", "target_not_found", 720L);

        RuntimeTaskResult result = settings.getLastRuntimeResult().orElseThrow();
        assertEquals("target_not_found", result.outcomeKind());
        assertEquals(720L, result.recordedAtTick());
    }

    @Test
    void storesInventorySpecificOutcomeKindThroughActiveRecordHelper() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.beginRuntimeTask("task-inventory", "STORE_ITEMS_IN_CONTAINER");
        settings.recordRuntimeActionResultForActiveTask(false, "Wanted to store items, but no nearby chest or barrel was found", "container_not_found", 840L);

        RuntimeTaskResult result = settings.getLastRuntimeResult().orElseThrow();
        assertEquals("container_not_found", result.outcomeKind());
        assertEquals(840L, result.recordedAtTick());
    }

    @Test
    void storesInventoryRetrieveOutcomeKindThroughActiveRecordHelper() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.beginRuntimeTask("task-retrieve", "RETRIEVE_ITEMS_FROM_CONTAINER");
        settings.recordRuntimeActionResultForActiveTask(false, "No matching items retrieved from nearby container", "container_no_matching_items", 900L);

        RuntimeTaskResult result = settings.getLastRuntimeResult().orElseThrow();
        assertEquals("container_no_matching_items", result.outcomeKind());
        assertEquals(900L, result.recordedAtTick());
    }

    @Test
    void storesUtilitySpecificOutcomeKindThroughActiveRecordHelper() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.beginRuntimeTask("task-utility", "TOGGLE_BLOCK");
        settings.recordRuntimeActionResultForActiveTask(false, "Reached a nearby utility block, but the toggled state did not verify", "toggle_unverified", 960L);

        RuntimeTaskResult result = settings.getLastRuntimeResult().orElseThrow();
        assertEquals("toggle_unverified", result.outcomeKind());
        assertEquals(960L, result.recordedAtTick());
    }

    @Test
    void storesTradeSpecificOutcomeKindThroughActiveRecordHelper() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.beginRuntimeTask("task-trade", "OPEN_VILLAGER_TRADE");
        settings.recordRuntimeActionResultForActiveTask(false, "Reached a nearby merchant, but there were no visible trade offers", "offers_not_visible", 1020L);

        RuntimeTaskResult result = settings.getLastRuntimeResult().orElseThrow();
        assertEquals("offers_not_visible", result.outcomeKind());
        assertEquals(1020L, result.recordedAtTick());
    }

    @Test
    void storesInventoryTakeSpecificOutcomeKindThroughActiveRecordHelper() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.beginRuntimeTask("task-take", "TAKE_ITEMS_FROM_PLAYER");
        settings.recordRuntimeActionResultForActiveTask(false, "Owner transfer offered no matching items", "owner_transfer_no_matching_items", 1080L);

        RuntimeTaskResult result = settings.getLastRuntimeResult().orElseThrow();
        assertEquals("owner_transfer_no_matching_items", result.outcomeKind());
        assertEquals(1080L, result.recordedAtTick());
    }

    @Test
    void storesInventoryEquipSpecificOutcomeKindThroughActiveRecordHelper() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.beginRuntimeTask("task-equip", "EQUIP_ITEM");
        settings.recordRuntimeActionResultForActiveTask(false, "Requested carried equipment did not verify after equip attempt", "equipment_unverified", 1140L);

        RuntimeTaskResult result = settings.getLastRuntimeResult().orElseThrow();
        assertEquals("equipment_unverified", result.outcomeKind());
        assertEquals(1140L, result.recordedAtTick());
    }


    @Test
    void keepsPreferredIdleDirectiveAndRecentPlayerCommandHold() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setPreferredIdleDirective(CompanionDirective.WAIT);
        settings.markRecentPlayerCommand(100L, 240L);

        assertEquals(CompanionDirective.WAIT, settings.resolvePostTaskDirective(true));
        assertTrue(settings.hasRecentPlayerCommandHold(200L));
        assertFalse(settings.hasRecentPlayerCommandHold(400L));
    }

    @Test
    void normalizesFollowDistanceOverride() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setRequestedFollowDistanceOverride(6.5D);
        assertEquals(6.5D, settings.getRequestedFollowDistanceOverride());

        settings.setRequestedFollowDistanceOverride(0.0D);
        assertEquals(-1.0D, settings.getRequestedFollowDistanceOverride());
    }

    @Test
    void storesAndClearsPlannerRetrievedMemories() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setPlannerRetrievedMemories(List.of("Evaluation: action=GATHER_RESOURCE, target=wood", "Relevant demonstration: DELIVER_ITEMS_TO_PLAYER:diamond"));
        settings.setPlannerReliedMemoryComponentKeys(List.of("retrieval_component_semantic_storage_policy_rare_deliver_to_owner", "retrieval_component_demo_pattern_gather_wood"));
        settings.setPlannerReliedMemoryComponentSummaries(List.of("semantic:storage_policy.rare=deliver_to_owner", "demo:Pattern: gather wood near forest edge"));
        settings.setPlannerRetrievedBundleKey("gather|wood|bulk|storage|relevant|demo");
        settings.setPlannerRetrievedBundleSummary("bundle=gather|wood|bulk|storage|relevant|demo, prior_score=1.20");

        assertEquals(2, settings.getPlannerRetrievedMemories().size());
        assertEquals(2, settings.getPlannerReliedMemoryComponentKeys().size());
        assertTrue(settings.getPlannerRetrievedMemories().getFirst().contains("GATHER_RESOURCE"));

        settings.markPlannerRetrievedMemoriesCompleted();
        assertTrue(settings.getPlannerRetrievedMemories().isEmpty());
        assertTrue(settings.getPlannerReliedMemoryComponentKeys().isEmpty());
        assertEquals(2, settings.getCompletedPlannerRetrievedMemories().size());
        assertEquals(2, settings.getCompletedPlannerReliedMemoryComponentKeys().size());
        assertEquals("gather|wood|bulk|storage|relevant|demo", settings.getCompletedPlannerRetrievedBundleKey());
        assertTrue(settings.getCompletedPlannerRetrievedBundleSummary().contains("prior_score=1.20"));

        settings.clearCompletedPlannerRetrievedMemories();
        assertTrue(settings.getCompletedPlannerRetrievedMemories().isEmpty());
        assertTrue(settings.getCompletedPlannerReliedMemoryComponentKeys().isEmpty());
        assertEquals("", settings.getCompletedPlannerRetrievedBundleKey());
    }
}



