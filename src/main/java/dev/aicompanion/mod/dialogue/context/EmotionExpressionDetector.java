package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.dialogue.RegistryLexicon;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class EmotionExpressionDetector {
    private static final Map<String, String> EMOTION_KEYWORDS = RegistryLexicon.getEmotionKeywords();
    private static final double BASE_INTENSITY = 1.0D;
    private static final double EXCLAMATION_BONUS = 0.25D;
    private static final double EMPHASIS_BONUS = 0.25D;

    public Optional<String> detect(String input) {
        if (input == null || input.isBlank()) {
            return Optional.empty();
        }
        String normalized = input.toLowerCase(Locale.ROOT);
        return EMOTION_KEYWORDS.entrySet().stream()
            .filter(entry -> normalized.contains(entry.getKey()))
            .map(Map.Entry::getValue)
            .findFirst();
    }

    public double getEmotionIntensity(String input) {
        if (input == null || input.isBlank()) {
            return 0.0D;
        }
        double intensity = BASE_INTENSITY;
        intensity += countOccurrences(input, '!') * EXCLAMATION_BONUS;
        if (RegistryLexicon.matchesEmphasis(input)) {
            intensity += EMPHASIS_BONUS;
        }
        return intensity;
    }

    public PlayerTone detectTone(String playerMessage) {
        String normalized = playerMessage == null ? "" : playerMessage.toLowerCase(Locale.ROOT);
        if (RegistryLexicon.matchesToneUrgent(normalized)) {
            return PlayerTone.URGENT;
        }
        if (RegistryLexicon.matchesTonePositive(normalized)) {
            return PlayerTone.POSITIVE;
        }
        if (RegistryLexicon.matchesToneNegative(normalized)) {
            return PlayerTone.NEGATIVE;
        }
        return PlayerTone.NEUTRAL;
    }

    public boolean shouldAdaptResponse(PlayerTone tone, EmotionState companionEmotion) {
        PlayerTone resolvedTone = tone == null ? PlayerTone.NEUTRAL : tone;
        EmotionState resolvedEmotion = companionEmotion == null ? EmotionState.CALM : companionEmotion;
        return resolvedTone == PlayerTone.URGENT
            || (resolvedTone == PlayerTone.NEGATIVE && resolvedEmotion != EmotionState.HAPPY)
            || (resolvedTone == PlayerTone.POSITIVE && resolvedEmotion == EmotionState.SAD);
    }

    private int countOccurrences(String value, char needle) {
        int count = 0;
        for (int index = 0; index < value.length(); index++) {
            if (value.charAt(index) == needle) {
                count++;
            }
        }
        return count;
    }

    public enum PlayerTone {
        POSITIVE,
        NEGATIVE,
        NEUTRAL,
        URGENT
    }
}
