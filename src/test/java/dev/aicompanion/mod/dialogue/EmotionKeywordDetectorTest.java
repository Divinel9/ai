package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.dialogue.EmotionKeywordDetector.PlayerEmotion;
import org.junit.jupiter.api.Test;

final class EmotionKeywordDetectorTest {

    @Test
    void positiveKeywordDetected() {
        assertEquals(PlayerEmotion.POSITIVE, EmotionKeywordDetector.detect("고마워 정말!"));
    }

    @Test
    void negativeKeywordDetected() {
        assertEquals(PlayerEmotion.NEGATIVE, EmotionKeywordDetector.detect("짜증나 진짜"));
    }

    @Test
    void neutralForPlainText() {
        assertEquals(PlayerEmotion.NEUTRAL, EmotionKeywordDetector.detect("나무 캐줘"));
    }

    @Test
    void nullIsNeutral() {
        assertEquals(PlayerEmotion.NEUTRAL, EmotionKeywordDetector.detect(null));
    }

    @Test
    void blankIsNeutral() {
        assertEquals(PlayerEmotion.NEUTRAL, EmotionKeywordDetector.detect(""));
    }

    @Test
    void multiplePositiveKeywords() {
        assertEquals(PlayerEmotion.POSITIVE, EmotionKeywordDetector.detect("잘했어 최고야"));
    }
}
