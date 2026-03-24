package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.entity.player.PlayerEntity;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class LearningAdjustmentSurfaceTest {
    @Test
    void feedbackDetectorsAndReinforcerShareWeightedSignals() {
        PositiveFeedbackDetector positive = new PositiveFeedbackDetector();
        NegativeFeedbackDetector negative = new NegativeFeedbackDetector();
        RewardReinforcer reinforcer = new RewardReinforcer();

        assertTrue(positive.scoreFeedback("task:success:build_complete", 1, 2, true) > 0.5D);
        assertTrue(negative.scoreFeedback("task:failed:blocked", 3, 1, true) > 0.5D);

        reinforcer.onSuccess("build_house");
        reinforcer.onPositiveFeedback("build_house");
        double boosted = reinforcer.getWeight("build_house");
        reinforcer.onNegativeFeedback("build_house");
        reinforcer.decayFeedback();
        assertTrue(boosted > RewardReinforcer.DEFAULT_WEIGHT);
        assertTrue(reinforcer.feedbackBias("build_house") < RewardReinforcer.POSITIVE_REINFORCEMENT);
    }

    @Test
    void instructionObservationAndPlayerPatternsProduceRoutineSignals() {
        InstructionLearner instructionLearner = new InstructionLearner();
        instructionLearner.learnFromInstruction("building", "direct_teach");
        instructionLearner.learnFromInstruction("building", "direct_teach");
        instructionLearner.learnFromInstruction("building", "direct_teach");
        assertTrue(instructionLearner.shouldSuggestRoutine("building", "direct_teach"));
        assertEquals("building:direct_teach", instructionLearner.suggestRoutine());

        PlayerEntity player = Mockito.mock(PlayerEntity.class);
        Mockito.when(player.getUuidAsString()).thenReturn("player-1");
        ObservationalLearner observationalLearner = new ObservationalLearner();
        for (int i = 0; i < 5; i++) {
            observationalLearner.learnFromObservation("mining", player, "mining");
        }
        assertTrue(observationalLearner.imitationConfidence(player, "mining") >= 1.0D);
        assertEquals("mining", observationalLearner.preferredObservedAction(player));

        PlayerPatternTracker tracker = new PlayerPatternTracker();
        tracker.recordPlayerAction("mine", 6000L);
        tracker.recordPlayerAction("smelt", 6200L);
        tracker.recordPlayerAction("mine", 6400L);
        tracker.recordPlayerAction("smelt", 6600L);
        assertEquals("mine", tracker.predictPlayerAction(6100L).orElseThrow());
        assertTrue(tracker.commonTransitions(1).get(0).contains("mine->smelt"));
    }

    @Test
    void transferTrialAndSummarySurfacesReadLearningState() {
        LearningRateAdapter adapter = new LearningRateAdapter();
        assertTrue(adapter.adaptRate("mining", 15, 1) > adapter.adaptRate("mining", 85, 8));
        assertTrue(adapter.adaptRate("combat", 30, 2, 1.0D, 600L) > adapter.adaptRate("combat", 30, 2, 0.0D, 0L));

        KnowledgeTransferEngine transferEngine = new KnowledgeTransferEngine();
        assertEquals(0.3F, transferEngine.calculateTransferBonus("mining", "digging"));
        assertTrue(transferEngine.transferableTargets("mining", List.of("digging", "combat")).containsKey("digging"));

        TrialAndErrorLearner trialLearner = new TrialAndErrorLearner();
        trialLearner.recordTrial("lava_escape", "bridge", false);
        trialLearner.recordTrial("lava_escape", "pillar", true);
        trialLearner.recordTrial("lava_escape", "pillar", true);
        trialLearner.recordTrial("lava_escape", "pillar", true);
        trialLearner.recordTrial("lava_escape", "pillar", true);
        assertEquals("pillar", trialLearner.chooseAction("lava_escape"));

        LearningEngine engine = new LearningEngine();
        engine.recordTaskResult("mine_iron", true);
        engine.recordTaskResult("mine_iron", true);
        engine.recordTaskResult("build_house", true);
        engine.tick(100L);
        String summary = new DailyLearningSummaryV2().generateForEngine(engine, 3, 24000L);
        assertTrue(summary.startsWith("learning:daily_v2:day=1"));
        assertTrue(summary.contains(":patterns="));
    }
}
