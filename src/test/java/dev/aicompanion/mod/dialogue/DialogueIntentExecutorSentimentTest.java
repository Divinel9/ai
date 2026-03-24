package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.ai.confidence.MasteryTracker;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

final class DialogueIntentExecutorSentimentTest {
    @Test
    void praiseMessagesAreDetectedForRuntimeApplication() {
        assertTrue(DialogueIntentExecutor.shouldApplyPraiseForTest("정말 잘했어"));
        assertTrue(DialogueIntentExecutor.shouldApplyPraiseForTest("고마워"));
        assertFalse(DialogueIntentExecutor.shouldApplyPraiseForTest("철광석 캐줘"));
    }

    @Test
    void criticismMessagesAreDetectedForRuntimeApplication() {
        assertTrue(DialogueIntentExecutor.shouldApplyCriticismForTest("왜 그렇게 못해"));
        assertTrue(DialogueIntentExecutor.shouldApplyCriticismForTest("실망이야"));
        assertFalse(DialogueIntentExecutor.shouldApplyCriticismForTest("같이 가자"));
    }

    @Test
    void praiseMapsToHappyEmotion() {
        assertEquals(EmotionState.HAPPY, DialogueIntentExecutor.resolveSentimentEmotionForTest("정말 잘했어"));
    }

    @Test
    void criticismMapsToAlertEmotionAtLowTrust() {
        // At trust=0 (default for test), criticism triggers ALERT rather than SAD
        assertEquals(EmotionState.ALERT, DialogueIntentExecutor.resolveSentimentEmotionForTest("왜 그렇게 못해"));
    }

    @Test
    void neutralMessageKeepsCalmEmotion() {
        assertEquals(EmotionState.CALM, DialogueIntentExecutor.resolveSentimentEmotionForTest("같이 가자"));
    }

    @Test
    void speakTriggerStatusMatchesEmotion() {
        assertEquals("emotion:speak:happy", DialogueIntentExecutor.speakTriggerStatusForTest(EmotionState.HAPPY));
        assertEquals("emotion:speak:calm", DialogueIntentExecutor.speakTriggerStatusForTest(EmotionState.CALM));
    }

    @Test
    void masteryLevelUpStatusMatchesEmitterFormat() {
        assertEquals(
            "confidence:mastery_level_up=combat:skilled",
            DialogueIntentExecutor.masteryLevelUpStatusForTest("combat", MasteryTracker.MasteryLevel.SKILLED)
        );
    }
}
