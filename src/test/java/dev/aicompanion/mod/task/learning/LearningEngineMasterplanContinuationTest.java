package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.dialogue.ContextResolver.Direction8;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskPriority;
import dev.aicompanion.mod.task.goal.GoalPriority;
import dev.aicompanion.mod.task.goal.LongTermGoal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class LearningEngineMasterplanContinuationTest {
    @Test
    void trackerAliasesAndDeciderSurfaceStayUsable() {
        TaskSuccessTracker tracker = new TaskSuccessTracker();
        tracker.recordResult("build_house", true);
        tracker.recordResult("build_house", true);
        tracker.recordResult("mine_iron", false);
        assertEquals(1.0F, tracker.getSuccessRateFloat("build_house"), 0.0001F);

        RewardReinforcer reinforcer = new RewardReinforcer();
        reinforcer.onSuccess("build_house");
        LearningBasedDecider decider = new LearningBasedDecider(tracker, reinforcer, new Random(0L));
        CompanionTask best = decider.decide(List.of(
            new CompanionTask("mine_iron", "", "test", null, 0L, ""),
            new CompanionTask("build_house", "", "test", null, 0L, "")
        ));
        assertEquals("build_house", best.actionId());
        assertTrue(new LearningReporter().generateStatus(tracker).startsWith("learning:report:tracked_types=2"));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Test
    void deciderDropsUnsafeRawCandidatesWithoutClassCastNoise() {
        TaskSuccessTracker tracker = new TaskSuccessTracker();
        tracker.recordResult("build_house", true);
        tracker.recordResult("mine_iron", false);

        RewardReinforcer reinforcer = new RewardReinforcer();
        reinforcer.onSuccess("build_house");
        LearningBasedDecider decider = new LearningBasedDecider(tracker, reinforcer, new Random(0L));

        List pollutedActions = List.of(123, "mine_iron", "build_house");
        assertEquals("build_house", decider.decideBestAction((List<String>) pollutedActions));

        List pollutedTasks = List.of(
            "invalid",
            new CompanionTask("mine_iron", "", "test", null, 0L, ""),
            new CompanionTask("build_house", "", "test", null, 0L, "")
        );
        CompanionTask best = decider.decide((List<CompanionTask>) pollutedTasks);
        assertEquals("build_house", best.actionId());
        assertNull(decider.decide((List<CompanionTask>) (List) List.of("broken", 1)));
    }

    @Test
    void failureTransferConfidenceAndSchedulingHelpersWorkTogether() {
        FailurePatternAnalyzer analyzer = new FailurePatternAnalyzer();
        Map<dev.aicompanion.mod.task.FailureReason, Float> patterns = analyzer.analyzePatterns(List.of(
            dev.aicompanion.mod.task.FailureReason.PATH_BLOCKED,
            dev.aicompanion.mod.task.FailureReason.PATH_BLOCKED,
            dev.aicompanion.mod.task.FailureReason.NO_TARGET
        ));
        assertTrue(patterns.get(dev.aicompanion.mod.task.FailureReason.PATH_BLOCKED) > patterns.get(dev.aicompanion.mod.task.FailureReason.NO_TARGET));

        TaskSuccessTracker tracker = new TaskSuccessTracker();
        tracker.recordResult("mine_iron", true);
        tracker.recordResult("mine_iron", true);
        assertTrue(new TransferLearner().transferScore("mine_iron", "mine_gold", tracker) > 0.0D);
        assertEquals(0.5D, new LearningConfidence().confidenceForSamples(5), 0.0001D);
        assertEquals(TaskPriority.HIGH, new LearningPriorityAdjuster().adjust("mine_iron", tracker));
        assertEquals(1200L, new LearningTimeAllocator().allocateTicks("mine_iron", new TimeEfficiencyTracker()));
        LearningVisualizationData visualizationData = new LearningVisualizationData();
        assertEquals(3, visualizationData.getTrend("mine_iron", 3, tracker).size());
        assertTrue(visualizationData.getTrend("mine_iron", 3, tracker).get(0) < visualizationData.getTrend("mine_iron", 3, tracker).get(2));
        assertTrue(visualizationData.emitCode(Map.of("mining", 45, "combat", 10)).contains(":top=mining"));
    }

    @Test
    void domainLearnersAndResourcePoliciesRemainDeterministic() {
        MiningEfficiencyLearner mining = new MiningEfficiencyLearner();
        mining.record("diamond", -58);
        assertEquals(-58, mining.getOptimalDepth("diamond"));

        BiomeStrategyLearner biome = new BiomeStrategyLearner();
        biome.record("desert", "build_indoor", "day");
        assertEquals("build_indoor", biome.getStrategy("desert").action());

        BuildEfficiencyLearner build = new BuildEfficiencyLearner();
        build.record("house", List.of("floor", "wall", "roof"));
        assertEquals(List.of("floor", "wall", "roof"), build.getBestOrder("house"));

        TradeEfficiencyLearner trade = new TradeEfficiencyLearner();
        trade.record("villager_a", 4.0D);
        trade.record("villager_b", 2.0D);
        assertEquals("villager_a", trade.getPreferredTrader());

        FarmEfficiencyLearner farm = new FarmEfficiencyLearner();
        farm.record("wheat", 12);
        farm.record("carrot", 8);
        assertEquals("wheat", farm.getBestCrop());

        ResourceConsumptionLearner consumption = new ResourceConsumptionLearner();
        consumption.record("torch", 7);
        assertEquals(14, new LearnedResourceManager().getRecommendedStock("torch", consumption));
        LearnedLocationPreference locationPreference = new LearnedLocationPreference();
        locationPreference.record("mine", new BlockPos(1, 64, 1));
        assertEquals("mine_entrance", locationPreference.getPreferredLocation("mine").map(pos -> "mine_entrance").orElseThrow());
    }

    @Test
    void learnedDecisionHelpersAndSystemManagerExposeStructuredOutputs() {
        EnvironmentRiskTracker riskTracker = new EnvironmentRiskTracker();
        riskTracker.recordRisk(new BlockPos(0, 64, 0), 0.9F);
        assertTrue(new LearnedRiskAvoider().shouldAvoid(new BlockPos(0, 64, 0), "mine", riskTracker));
        assertEquals(Optional.of("pickaxe"), new LearnedToolSelector().selectTool("stone_ore"));
        assertEquals("cooked_beef", new LearnedFoodSelector().selectFood(true));
        assertEquals(Direction8.NORTH, new LearnedExplorationBias().getExplorationBias());
        assertEquals("stone", new LearnedMaterialPreference().choose(Map.of("wood", 0.4D, "stone", 0.8D)));
        assertEquals("trader_b", new LearnedTraderPreference().choose(Map.of("trader_a", 0.2D, "trader_b", 0.9D)));
        assertFalse(new LearnedCombatDecider().shouldFight("warden", 1, 20.0F));
        assertEquals("learning:growth:initial=20:current=70:improvement=50", new GrowthReporter().summarize(0.2D, 0.7D));
        assertEquals(12500L, new LearnedSleepTiming().getOptimalSleepTick());
        assertEquals("food", new LearnedRecoveryStrategy().choose(false, true));
        assertTrue(new LearnedInventoryPolicy().shouldKeep("torch", Set.of("torch", "pickaxe")));
        assertEquals("learning:import:ok", new LearningDataImporter().importJson("{\"x\":1}"));
        assertEquals(0.3D, new LearnedCooperationPattern().efficiencyDelta(true, 0.4D, 0.7D), 0.0001D);
        assertEquals(LearningConfig.DEFAULT_MAX_SAMPLES, LearningConfig.defaults().maxSamples());

        LearningSystemManager manager = new LearningSystemManager();
        assertNotNull(manager.engine());
        assertTrue(manager.getLearningReport().startsWith("learning:report:tracked_types="));
        assertTrue(manager.getLearningReport().contains(":recovery="));
        assertTrue(manager.getLearningReport().contains(":combat_distance="));
        assertTrue(manager.getLearningReport().contains(":visual=learning:visualization:"));
        assertTrue(manager.engine().integrationHealthStatus().startsWith("learning:health:integration:"));
        assertTrue(manager.engine().integrationHealthStatus().contains(":recovery="));
        assertTrue(manager.contextSnapshot().containsKey("learning_recovery"));
        assertTrue(manager.contextSnapshot().containsKey("learning_cooperation"));
        assertTrue(manager.contextSnapshot().containsKey("learning_nether"));
        assertEquals(List.of(), new LearningLeaderboard().getTopLearned(3, manager.engine().successTracker()));
        LongTermGoal goal = new LongTermGoal("g1", "goal", "build_house", 1, 0, 0L, GoalPriority.BUILDING);
        assertEquals(goal, new LearnedGoalPrioritizer().choose(List.of(goal), manager.engine().successTracker()));
        assertEquals("learning:health:empty", new LearningHealthChecker().check(new TaskSuccessTracker()));
    }
}
