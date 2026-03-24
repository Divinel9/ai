package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;

public final class EmotionExpressiveDialogue {
    public ExpressiveLine apply(String baseLine, EmotionState emotionState) {
        String text = baseLine == null ? "" : baseLine.trim();
        EmotionState emotion = emotionState == null ? EmotionState.CALM : emotionState;
        String tone = switch (emotion) {
            case EXCITED -> "bright";
            case AFRAID -> "shaky";
            case ALERT -> "sharp";
            case HAPPY -> "warm";
            default -> "steady";
        };
        String statusCode = "dialogue:emotion_tone:" + tone;
        return new ExpressiveLine(text, tone, statusCode);
    }

    public record ExpressiveLine(String text, String tone, String statusCode) {
    }
}
