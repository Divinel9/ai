package dev.aicompanion.mod.planner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.behavior.AutonomyLevel;
import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import dev.aicompanion.mod.behavior.CompanionDirective;
import org.junit.jupiter.api.Test;

final class PlannerLoopRegressionTest {
    @Test
    void allowsPlannerAttemptForIdleCloseSupportMode() {
        assertTrue(PlannerLoop.shouldAllowPlannerAttemptForTest(
            true,
            false,
            false,
            AutonomyLevel.CLOSE_SUPPORT,
            0,
            false,
            400L,
            0L
        ));
    }

    @Test
    void blocksPlannerAttemptWhenOwnerIsMissing() {
        assertFalse(PlannerLoop.shouldAllowPlannerAttemptForTest(
            false,
            false,
            false,
            AutonomyLevel.CLOSE_SUPPORT,
            0,
            false,
            400L,
            0L
        ));
    }

    @Test
    void blocksPlannerAttemptWhileFirstContactIsActive() {
        assertFalse(PlannerLoop.shouldAllowPlannerAttemptForTest(
            true,
            true,
            false,
            AutonomyLevel.CLOSE_SUPPORT,
            0,
            false,
            400L,
            0L
        ));
    }

    @Test
    void blocksPlannerAttemptWhenTargetAlreadyActive() {
        assertFalse(PlannerLoop.shouldAllowPlannerAttemptForTest(
            true,
            false,
            true,
            AutonomyLevel.CLOSE_SUPPORT,
            0,
            false,
            400L,
            0L
        ));
    }

    @Test
    void blocksPlannerAttemptInsideAutonomyThrottleWindow() {
        assertFalse(PlannerLoop.shouldAllowPlannerAttemptForTest(
            true,
            false,
            false,
            AutonomyLevel.CLOSE_SUPPORT,
            0,
            false,
            120L,
            0L
        ));
    }

    @Test
    void blocksPlannerAttemptWhileRecentPlayerCommandHoldIsActive() {
        assertFalse(PlannerLoop.shouldAllowPlannerAttemptForTest(
            true,
            false,
            false,
            AutonomyLevel.BALANCED,
            0,
            true,
            400L,
            0L
        ));
    }

    @Test
    void blocksPlannerAttemptWhileTaskQueueIsNotEmpty() {
        assertFalse(PlannerLoop.shouldAllowPlannerAttemptForTest(
            true,
            false,
            false,
            AutonomyLevel.BALANCED,
            1,
            false,
            400L,
            0L
        ));
    }

    @Test
    void marksRecentMovementActionsSatisfiedWhenTheirRuntimeStateMatches() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setCurrentDirective(CompanionDirective.GUARD_AREA);
        assertTrue(PlannerLoop.isSatisfiedForActionForTest(settings, "GUARD_AREA"));

        settings.setCurrentDirective(CompanionDirective.PATROL_AREA);
        assertTrue(PlannerLoop.isSatisfiedForActionForTest(settings, "PATROL_AREA"));

        settings.setCurrentDirective(CompanionDirective.FOLLOW_PLAYER);
        settings.setRequestedExplorationTarget("");
        assertTrue(PlannerLoop.isSatisfiedForActionForTest(settings, "LEAD_WAY"));
    }

    @Test
    void keepsCombatActionActiveUntilRequestClears() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setCurrentDirective(CompanionDirective.COMBAT_SUPPORT);
        settings.setRequestedCombatTarget("hostile");
        settings.setLastWorkCycleSummary("combat:engage");
        assertFalse(PlannerLoop.isSatisfiedForActionForTest(settings, "COMBAT_SUPPORT"));

        settings.setRequestedCombatTarget("");
        settings.setCurrentDirective(CompanionDirective.FOLLOW_PLAYER);
        settings.setLastWorkCycleSummary("combat:kill");
        assertTrue(PlannerLoop.isSatisfiedForActionForTest(settings, "COMBAT_SUPPORT"));
    }

    @Test
    void marksRecentUtilityFarmingAndBuildActionsSatisfiedOnceRequestsClear() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setRequestedUtilityAction("");
        settings.setRequestedFarmingAction("");
        settings.setRequestedBuild("");
        settings.setRequestedRecoveryMode("");
        assertTrue(PlannerLoop.isSatisfiedForActionForTest(settings, "RING_BELL"));
        assertTrue(PlannerLoop.isSatisfiedForActionForTest(settings, "PLAY_JUKEBOX"));
        assertTrue(PlannerLoop.isSatisfiedForActionForTest(settings, "PREPARE_FARMLAND"));
        assertTrue(PlannerLoop.isSatisfiedForActionForTest(settings, "BUILD_STRUCTURE"));
        assertTrue(PlannerLoop.isSatisfiedForActionForTest(settings, "RECOVER_TO_SAFETY"));

        settings.setRequestedUtilityAction("ring_bell");
        settings.setRequestedFarmingAction("prepare_farmland");
        settings.setRequestedBuild("small_house");
        settings.setRequestedRecoveryMode("retreat");
        settings.setCurrentDirective(CompanionDirective.BUILD_STRUCTURE);
        assertFalse(PlannerLoop.isSatisfiedForActionForTest(settings, "RING_BELL"));
        assertFalse(PlannerLoop.isSatisfiedForActionForTest(settings, "PLAY_JUKEBOX"));
        assertFalse(PlannerLoop.isSatisfiedForActionForTest(settings, "PREPARE_FARMLAND"));
        assertFalse(PlannerLoop.isSatisfiedForActionForTest(settings, "BUILD_STRUCTURE"));
        settings.setCurrentDirective(CompanionDirective.SURVIVAL_RECOVER);
        assertFalse(PlannerLoop.isSatisfiedForActionForTest(settings, "RECOVER_TO_SAFETY"));
    }

    @Test
    void keepsExploreActionActiveUntilExplorationRequestClears() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setCurrentDirective(CompanionDirective.EXPLORE_AREA);
        settings.setRequestedExplorationTarget("cave");
        assertFalse(PlannerLoop.isSatisfiedForActionForTest(settings, "EXPLORE_AREA"));

        settings.setRequestedExplorationTarget("");
        settings.setCurrentDirective(CompanionDirective.OBSERVE_WORLD);
        assertTrue(PlannerLoop.isSatisfiedForActionForTest(settings, "EXPLORE_AREA"));
    }

    @Test
    void treatsExplorationFailureSummaryAsTaskFailure() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setLastWorkCycleSummary("explore:failed:cave");
        assertEquals("explore:failed:cave", PlannerLoop.runtimeFailureReasonForTest(settings, "EXPLORE_AREA"));

        settings.setLastWorkCycleSummary("lead:failed:village");
        assertEquals("lead:failed:village", PlannerLoop.runtimeFailureReasonForTest(settings, "LEAD_WAY"));
    }

    @Test
    void treatsBuildGatherAndCombatAbortAsTaskFailures() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();

        settings.setLastWorkCycleSummary("build:failed");
        assertEquals("build:failed", PlannerLoop.runtimeFailureReasonForTest(settings, "BUILD_STRUCTURE"));

        settings.setLastWorkCycleSummary("gather:failed-break");
        assertEquals("gather:failed-break", PlannerLoop.runtimeFailureReasonForTest(settings, "GATHER_RESOURCE"));

        settings.setLastWorkCycleSummary("combat:abort");
        assertEquals("combat:abort", PlannerLoop.runtimeFailureReasonForTest(settings, "COMBAT_SUPPORT"));
    }

    @Test
    void ignoresNonFailureWorkCycleSummaries() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setLastWorkCycleSummary("explore:found:cave");
        assertTrue(PlannerLoop.runtimeFailureReasonForTest(settings, "EXPLORE_AREA").isBlank());

        settings.setLastWorkCycleSummary("build:progress:3/24");
        assertTrue(PlannerLoop.runtimeFailureReasonForTest(settings, "BUILD_STRUCTURE").isBlank());
    }

    @Test
    void prefersStructuredRuntimeSuccessForMatchingTask() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();

        settings.beginRuntimeTask("task-1", "STORE_ITEMS_IN_CONTAINER");
        settings.recordRuntimeActionResultForActiveTask(true, "Stored carried items in container");

        assertTrue(PlannerLoop.hasStructuredRuntimeSuccessForTest(settings, "task-1", "STORE_ITEMS_IN_CONTAINER"));
        assertFalse(PlannerLoop.hasStructuredRuntimeFailureForTest(settings, "task-1", "STORE_ITEMS_IN_CONTAINER"));
    }

    @Test
    void prefersStructuredRuntimeFailureForMatchingTask() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();

        settings.beginRuntimeTask("task-2", "DELIVER_ITEMS_TO_PLAYER");
        settings.recordRuntimeActionResultForActiveTask(false, "Owner handoff found no matching items");
        settings.setLastWorkCycleSummary("inventory:owner-handoff");

        assertTrue(PlannerLoop.hasStructuredRuntimeFailureForTest(settings, "task-2", "DELIVER_ITEMS_TO_PLAYER"));
        assertTrue(PlannerLoop.runtimeFailureReasonForTest(settings, "DELIVER_ITEMS_TO_PLAYER").isBlank());
    }

    @Test
    void prefersStructuredDigSuccessForMatchingTask() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();

        settings.beginRuntimeTask("task-3", "DIG_TERRAIN");
        settings.recordRuntimeActionResultForActiveTask(true, "Finished terrain task after removing 2 block(s): flatten near player");
        settings.setLastWorkCycleSummary("dig:failed");

        assertTrue(PlannerLoop.hasStructuredRuntimeSuccessForTest(settings, "task-3", "DIG_TERRAIN"));
        assertFalse(PlannerLoop.hasStructuredRuntimeFailureForTest(settings, "task-3", "DIG_TERRAIN"));
    }

    @Test
    void prefersStructuredDigFailureForMatchingTask() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();

        settings.beginRuntimeTask("task-4", "DIG_TERRAIN");
        settings.recordRuntimeActionResultForActiveTask(false, "Failed to verify terrain removal at 1, 64, 1");
        settings.setLastWorkCycleSummary("dig:block");

        assertTrue(PlannerLoop.hasStructuredRuntimeFailureForTest(settings, "task-4", "DIG_TERRAIN"));
        assertTrue(PlannerLoop.isSatisfiedForActionForTest(settings, "DIG_TERRAIN"));
    }

    @Test
    void prefersStructuredCombatSuccessForMatchingTask() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();

        settings.beginRuntimeTask("task-5", "COMBAT_SUPPORT");
        settings.recordRuntimeActionResultForActiveTask(true, "Won a nearby combat engagement against Zombie");
        settings.setLastWorkCycleSummary("combat:abort");

        assertTrue(PlannerLoop.hasStructuredRuntimeSuccessForTest(settings, "task-5", "COMBAT_SUPPORT"));
        assertFalse(PlannerLoop.hasStructuredRuntimeFailureForTest(settings, "task-5", "COMBAT_SUPPORT"));
    }

    @Test
    void prefersStructuredCombatFailureForMatchingTask() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();

        settings.beginRuntimeTask("task-6", "COMBAT_SUPPORT");
        settings.recordRuntimeActionResultForActiveTask(false, "Could not reach combat target skeleton");
        settings.setLastWorkCycleSummary("combat:kill");

        assertTrue(PlannerLoop.hasStructuredRuntimeFailureForTest(settings, "task-6", "COMBAT_SUPPORT"));
        assertFalse(PlannerLoop.hasStructuredRuntimeSuccessForTest(settings, "task-6", "COMBAT_SUPPORT"));
    }

    @Test
    void prefersStructuredBuildSuccessForMatchingTask() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();

        settings.beginRuntimeTask("task-7", "BUILD_STRUCTURE");
        settings.recordRuntimeActionResultForActiveTask(true, "Finished structure build near 5, 64, 5 with 24 verified placements");
        settings.setLastWorkCycleSummary("build:failed");

        assertTrue(PlannerLoop.hasStructuredRuntimeSuccessForTest(settings, "task-7", "BUILD_STRUCTURE"));
        assertFalse(PlannerLoop.hasStructuredRuntimeFailureForTest(settings, "task-7", "BUILD_STRUCTURE"));
    }

    @Test
    void prefersStructuredBuildFailureForMatchingTask() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();

        settings.beginRuntimeTask("task-8", "BUILD_STRUCTURE");
        settings.recordRuntimeActionResultForActiveTask(false, "Stopped build because placement did not verify at 5,64,5");
        settings.setLastWorkCycleSummary("build:completed:24/24");

        assertTrue(PlannerLoop.hasStructuredRuntimeFailureForTest(settings, "task-8", "BUILD_STRUCTURE"));
        assertFalse(PlannerLoop.hasStructuredRuntimeSuccessForTest(settings, "task-8", "BUILD_STRUCTURE"));
    }

    @Test
    void prefersStructuredFarmSuccessForMatchingTask() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();

        settings.beginRuntimeTask("task-9", "PLANT_CROPS");
        settings.recordRuntimeActionResultForActiveTask(true, "Planted wheat on nearby farmland");
        settings.setLastWorkCycleSummary("farm:failed");

        assertTrue(PlannerLoop.hasStructuredRuntimeSuccessForTest(settings, "task-9", "PLANT_CROPS"));
        assertFalse(PlannerLoop.hasStructuredRuntimeFailureForTest(settings, "task-9", "PLANT_CROPS"));
    }

    @Test
    void prefersStructuredFarmFailureForMatchingTask() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();

        settings.beginRuntimeTask("task-10", "HARVEST_RIPE_CROPS");
        settings.recordRuntimeActionResultForActiveTask(false, "Wanted to harvest crops, but the harvested crop state did not verify");
        settings.setLastWorkCycleSummary("farm:harvested:wheat");

        assertTrue(PlannerLoop.hasStructuredRuntimeFailureForTest(settings, "task-10", "HARVEST_RIPE_CROPS"));
        assertFalse(PlannerLoop.hasStructuredRuntimeSuccessForTest(settings, "task-10", "HARVEST_RIPE_CROPS"));
    }

    @Test
    void prefersStructuredAnimalSuccessForMatchingTask() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();

        settings.beginRuntimeTask("task-11", "MILK_COW");
        settings.recordRuntimeActionResultForActiveTask(true, "Collected milk from nearby cow");
        settings.setLastWorkCycleSummary("animal:failed");

        assertTrue(PlannerLoop.hasStructuredRuntimeSuccessForTest(settings, "task-11", "MILK_COW"));
        assertFalse(PlannerLoop.hasStructuredRuntimeFailureForTest(settings, "task-11", "MILK_COW"));
    }

    @Test
    void prefersStructuredAnimalFailureForMatchingTask() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();

        settings.beginRuntimeTask("task-12", "SHEAR_SHEEP");
        settings.recordRuntimeActionResultForActiveTask(false, "Wanted to shear sheep, but the sheep did not become sheared");
        settings.setLastWorkCycleSummary("animal:sheared:sheep");

        assertTrue(PlannerLoop.hasStructuredRuntimeFailureForTest(settings, "task-12", "SHEAR_SHEEP"));
        assertFalse(PlannerLoop.hasStructuredRuntimeSuccessForTest(settings, "task-12", "SHEAR_SHEEP"));
    }

    @Test
    void prefersStructuredCraftSuccessForMatchingTask() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();

        settings.beginRuntimeTask("task-13", "CRAFT_RECIPE");
        settings.recordRuntimeActionResultForActiveTask(true, "Crafted 4x Torch at nearby crafting table");
        settings.setLastWorkCycleSummary("craft:failed:no-table");

        assertTrue(PlannerLoop.hasStructuredRuntimeSuccessForTest(settings, "task-13", "CRAFT_RECIPE"));
        assertFalse(PlannerLoop.hasStructuredRuntimeFailureForTest(settings, "task-13", "CRAFT_RECIPE"));
    }

    @Test
    void prefersStructuredCraftFailureForMatchingTask() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();

        settings.beginRuntimeTask("task-14", "SMELT_ITEMS");
        settings.recordRuntimeActionResultForActiveTask(false, "Wanted to smelt or cook, but no carried fuel was available");
        settings.setLastWorkCycleSummary("craft:queued-smelt");

        assertTrue(PlannerLoop.hasStructuredRuntimeFailureForTest(settings, "task-14", "SMELT_ITEMS"));
        assertFalse(PlannerLoop.hasStructuredRuntimeSuccessForTest(settings, "task-14", "SMELT_ITEMS"));
    }

    @Test
    void prefersStructuredUtilitySuccessForMatchingTask() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();

        settings.beginRuntimeTask("task-15", "TOGGLE_BLOCK");
        settings.recordRuntimeActionResultForActiveTask(true, "Toggled nearby utility block at 1, 64, 1");
        settings.setLastWorkCycleSummary("utility:failed:no-target");

        assertTrue(PlannerLoop.hasStructuredRuntimeSuccessForTest(settings, "task-15", "TOGGLE_BLOCK"));
        assertFalse(PlannerLoop.hasStructuredRuntimeFailureForTest(settings, "task-15", "TOGGLE_BLOCK"));
    }

    @Test
    void prefersStructuredUtilityFailureForMatchingTask() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();

        settings.beginRuntimeTask("task-16", "PLAY_JUKEBOX");
        settings.recordRuntimeActionResultForActiveTask(false, "Wanted to play a nearby jukebox, but no carried music disc was available");
        settings.setLastWorkCycleSummary("utility:played-jukebox");

        assertTrue(PlannerLoop.hasStructuredRuntimeFailureForTest(settings, "task-16", "PLAY_JUKEBOX"));
        assertFalse(PlannerLoop.hasStructuredRuntimeSuccessForTest(settings, "task-16", "PLAY_JUKEBOX"));
    }

    @Test
    void prefersStructuredTradeSuccessForMatchingTask() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();

        settings.beginRuntimeTask("task-17", "OPEN_VILLAGER_TRADE");
        settings.recordRuntimeActionResultForActiveTask(true, "Observed nearby merchant offers from farmer");
        settings.setLastWorkCycleSummary("trade:failed:no-merchant");

        assertTrue(PlannerLoop.hasStructuredRuntimeSuccessForTest(settings, "task-17", "OPEN_VILLAGER_TRADE"));
        assertFalse(PlannerLoop.hasStructuredRuntimeFailureForTest(settings, "task-17", "OPEN_VILLAGER_TRADE"));
    }

    @Test
    void prefersStructuredTradeFailureForMatchingTask() {
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();

        settings.beginRuntimeTask("task-18", "OPEN_VILLAGER_TRADE");
        settings.recordRuntimeActionResultForActiveTask(false, "Reached a nearby merchant, but there were no visible trade offers");
        settings.setLastWorkCycleSummary("trade:offers-visible");

        assertTrue(PlannerLoop.hasStructuredRuntimeFailureForTest(settings, "task-18", "OPEN_VILLAGER_TRADE"));
        assertFalse(PlannerLoop.hasStructuredRuntimeSuccessForTest(settings, "task-18", "OPEN_VILLAGER_TRADE"));
    }

    @Test
    void formatsPlannerPromptWithSeparateSemanticMemorySection() {
        String prompt = PlannerLoop.formatPlannerPromptForTest(
            "bundle=gather|wood|bulk|storage|relevant|demo, prior_score=1.20",
            "semantic:storage_policy_rare=1.40 | demo:pattern_gather_wood=0.95",
            "retrieval_component_semantic_storage_policy_rare_deliver_to_owner => semantic:storage_policy.rare=deliver_to_owner | retrieval_component_demo_pattern_gather_wood_near_fore => demo:Pattern: gather wood near forest edge",
            "storage_policy.rare=deliver_to_owner | Avoid strategies: explore_cave=-1.20",
            "Evaluation: action=GATHER_RESOURCE, target=wood, result=success",
            "Episode trends: gather_wood=3S/1F",
            "Pattern: gather wood near forest edge"
        );

        assertTrue(prompt.contains("Retrieval bundle memory: bundle=gather|wood|bulk|storage|relevant|demo, prior_score=1.20"));
        assertTrue(prompt.contains("Rationale-linked memory priors: semantic:storage_policy_rare=1.40 | demo:pattern_gather_wood=0.95"));
        assertTrue(prompt.contains("Memory citation catalog: retrieval_component_semantic_storage_policy_rare_deliver_to_owner => semantic:storage_policy.rare=deliver_to_owner"));
        assertTrue(prompt.contains("If you rely on listed memories, return their exact ids in memory_citations."));
        assertTrue(prompt.contains("Semantic memory: storage_policy.rare=deliver_to_owner | Avoid strategies: explore_cave=-1.20"));
        assertTrue(prompt.contains("Relevant past experience: Evaluation: action=GATHER_RESOURCE, target=wood, result=success"));
        assertTrue(prompt.contains("Recent memory: Episode trends: gather_wood=3S/1F"));
        assertTrue(prompt.contains("Learned demonstrations: Pattern: gather wood near forest edge"));
    }

    @Test
    void usesShorterIndependentThrottleWindow() {
        assertTrue(PlannerLoop.shouldAllowPlannerAttemptForTest(
            true,
            false,
            false,
            AutonomyLevel.INDEPENDENT,
            0,
            false,
            120L,
            0L
        ));
    }
}













