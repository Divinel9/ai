package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.memory.MemorySystem;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

final class LearningSystemPhase43Test {
    @Test
    void trackersAndReporterCoverCoreLearningContracts() {
        TaskSuccessTracker tracker = new TaskSuccessTracker();
        tracker.recordResult("build_house", true);
        tracker.recordResult("build_house", true);
        tracker.recordResult("build_house", true);
        tracker.recordResult("build_house", false);
        tracker.recordResult("build_house", false);
        assertEquals(0.6D, tracker.getSuccessRate("build_house"), 0.0001D);
        assertEquals("learning:reset:build_house", tracker.resetAction("build_house"));

        FailurePatternAnalyzer failurePatternAnalyzer = new FailurePatternAnalyzer();
        assertTrue(failurePatternAnalyzer.recordFailure("build_house", "no_material").isEmpty());
        assertTrue(failurePatternAnalyzer.recordFailure("build_house", "no_material").isEmpty());
        assertEquals("learning:strategy_change_needed:no_material", failurePatternAnalyzer.recordFailure("build_house", "no_material").orElseThrow());

        LearningReporter reporter = new LearningReporter();
        tracker.recordResult("mine_iron", true);
        tracker.recordResult("mine_iron", true);
        assertTrue(reporter.generateReport(tracker).getFirst().startsWith("learning:stat:"));
    }

    @Test
    void sequenceTimeRiskPatternAndAnomalyHelpersRemainStable() {
        ActionSequenceLearner sequenceLearner = new ActionSequenceLearner();
        for (int i = 0; i < 8; i++) {
            sequenceLearner.recordSequence("A", "B", true);
        }
        for (int i = 0; i < 2; i++) {
            sequenceLearner.recordSequence("A", "B", false);
        }
        for (int i = 0; i < 3; i++) {
            sequenceLearner.recordSequence("A", "C", true);
            sequenceLearner.recordSequence("A", "C", false);
        }
        assertEquals("B", sequenceLearner.getBestFollowUp("A").orElseThrow());

        TimeEfficiencyTracker timeTracker = new TimeEfficiencyTracker();
        for (int i = 0; i < 8; i++) timeTracker.recordWithTime("mine", true, true);
        for (int i = 0; i < 4; i++) timeTracker.recordWithTime("mine", false, true);
        for (int i = 0; i < 6; i++) timeTracker.recordWithTime("mine", false, false);
        assertEquals("day", timeTracker.getPreferredTime("mine"));

        EnvironmentRiskTracker riskTracker = new EnvironmentRiskTracker();
        for (int i = 0; i < 8; i++) riskTracker.recordDanger("cave", "lava");
        assertEquals("MEDIUM", riskTracker.getRiskLevel("cave"));

        PlayerPatternTracker patternTracker = new PlayerPatternTracker();
        for (int i = 0; i < 5; i++) patternTracker.recordPlayerAction("return_home", 13500L);
        assertEquals("return_home", patternTracker.predictPlayerAction(13500L).orElseThrow());

        MovingAverageTracker movingAverageTracker = new MovingAverageTracker();
        for (int i = 0; i < 7; i++) movingAverageTracker.recordResult("mine", true);
        for (int i = 0; i < 3; i++) movingAverageTracker.recordResult("mine", false);
        assertEquals(0.7D, movingAverageTracker.getMovingAverage("mine"), 0.0001D);
        assertEquals("learning:anomaly:mine:rate_drop=0.40", new AnomalyDetector().checkAnomaly("mine", 0.4D, 0.8D).orElseThrow());
    }

    @Test
    void memoryBridgeDeciderAlternativesAndWeightsWorkTogether() {
        TaskSuccessTracker tracker = new TaskSuccessTracker();
        tracker.recordResult("mine_diamond", false);
        tracker.recordResult("mine_iron", true);
        tracker.recordResult("mine_iron", true);
        tracker.recordResult("mine_iron", true);
        tracker.recordResult("mine_iron", true);
        tracker.recordResult("mine_iron", true);

        MemorySystem memory = new MemorySystem();
        LearningMemoryBridge bridge = new LearningMemoryBridge();
        bridge.saveToMemory(memory, tracker);

        TaskSuccessTracker restored = new TaskSuccessTracker();
        bridge.loadFromMemory(memory, restored);
        assertTrue(restored.getSuccessRate("mine_iron") > restored.getSuccessRate("mine_diamond"));

        RewardReinforcer reinforcer = new RewardReinforcer();
        reinforcer.onSuccess("mine_iron");
        LearningBasedDecider decider = new LearningBasedDecider(restored, reinforcer, new Random(0L));
        assertEquals("mine_iron", decider.decideBestAction(List.of("mine_diamond", "mine_iron")));

        assertEquals("mine", new AlternativeExplorer().extractCategory("mine_diamond"));
        assertEquals(Optional.of("mine_iron"), new AlternativeExplorer().findAlternative("mine_diamond", restored));
        assertEquals(1.2D, reinforcer.getWeight("mine_iron"), 0.0001D);
    }

    @Test
    void deciderUsesSafetyEnvironmentAndMemoryBridgeSignalsTogether() {
        LearningEngine engine = new LearningEngine();
        engine.recordCombatExperience("skeleton", "shield", true, 1, "shield", 100L);
        engine.recordCombatExperience("skeleton", "melee", false, 8, "sword", 120L);
        engine.recordMiningExperience("iron", 32, "desert", "iron_pickaxe", 120, true, null, 140L);
        engine.recordDeathExperience("creeper_explosion", new net.minecraft.util.math.BlockPos(4, 64, 4), "iron", "fight_creeper", 8, 18000L);
        engine.recordRecoveryExperience("food", true, 6.0D, false, 200L);
        engine.recordCollectionExperience("torch", 16, 200L, "cave", true, 220L);
        engine.recordInventoryUsage("torch", true, 16, 230L);
        engine.recordPlayerFeedback("shield_skeleton", true, 1.0D, 240L);
        engine.recordCooperativeCombatExperience("skeleton", "melee", "support", true, 2, 260L);
        engine.recordDimensionSurvivalExperience("nether", "lava", "return_home", true, 280L);

        LearningBasedDecider decider = engine.decider();
        assertEquals("shield_skeleton", decider.decideBestAction(List.of("melee_skeleton", "shield_skeleton"), "desert", "clear", "day", "skeleton"));
        assertTrue(engine.recommendedCombatDistance("skeleton") >= 4.0D);
        assertEquals("food", engine.preferredRecoveryAction(0.7D, false, true, false));
        assertTrue(engine.resourceCollectionEfficiency("torch") > 0.0D);
        assertTrue(engine.resourceBufferTarget("torch") >= 16);
        assertTrue(engine.socialBias("shield_skeleton") > 0.0D);
        assertEquals("support", engine.preferredCooperationRole("skeleton", "melee"));
        assertTrue(engine.nightActionBias("return_home") >= 0.0D);
        assertTrue(engine.weatherSurvivalBias("thunder", "return_home", 18000L) > 0.0D);
        assertTrue(engine.dimensionActionBias("nether", "return_home") > 0.0D);

        MemorySystem memory = new MemorySystem();
        LearningMemoryBridge bridge = new LearningMemoryBridge();
        bridge.saveToMemory(memory, engine, 200L);
        assertTrue(bridge.promoteImportantExperiences(memory, engine, 220L) > 0);
        assertFalse(bridge.recallRelevant(memory, "skeleton", 5).isEmpty());

        LearningEngine restored = new LearningEngine();
        bridge.loadFromMemory(memory, restored);
        assertTrue(restored.deathCount("creeper") >= 1);
    }
}
