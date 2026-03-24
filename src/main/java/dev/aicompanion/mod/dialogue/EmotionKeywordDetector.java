package dev.aicompanion.mod.dialogue;

import java.util.Locale;

public final class EmotionKeywordDetector {
    private static final String[] POSITIVE_KEYWORDS = {
        "고마워", "잘했어", "좋아", "훌륭해", "최고", "멋져", "고맙다", "감사해"
    };
    private static final String[] NEGATIVE_KEYWORDS = {
        "못하네", "왜 그래", "싫어", "별로", "짜증나", "못해", "나빠", "실망"
    };

    private EmotionKeywordDetector() {
    }

    public static PlayerEmotion detect(String text) {
        String normalized = text == null ? "" : text.toLowerCase(Locale.ROOT);
        if (normalized.isBlank()) return PlayerEmotion.NEUTRAL;
        for (String keyword : POSITIVE_KEYWORDS) {
            if (normalized.contains(keyword)) return PlayerEmotion.POSITIVE;
        }
        for (String keyword : NEGATIVE_KEYWORDS) {
            if (normalized.contains(keyword)) return PlayerEmotion.NEGATIVE;
        }
        return PlayerEmotion.NEUTRAL;
    }

    public enum PlayerEmotion {
        POSITIVE, NEGATIVE, NEUTRAL
    }
}
