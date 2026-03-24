package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.List;
import java.util.Locale;

public final class PraiseDetector {
    public static final long PRAISE_HAPPY_DURATION = 600L;
    private static final String RESPONSE_KEY = "praise_response";

    private PraiseDetector() {
    }

    public static boolean isPraise(String normalizedInput) {
        String text = normalizedInput == null ? "" : normalizedInput.toLowerCase(Locale.ROOT);
        return !RegistryLexicon.matchesSentimentRequestLike(text)
            && (containsAny(text, RegistryLexicon.getPraiseMarkers())
            || containsAny(text, RegistryLexicon.getStrongPraiseMarkers())
            || containsAny(text, RegistryLexicon.getGratitudeMarkers()));
    }

    public static String classifyPraise(String normalizedInput) {
        String text = normalizedInput == null ? "" : normalizedInput.toLowerCase(Locale.ROOT);
        if (RegistryLexicon.matchesStrongPraiseKeyword(text)) {
            return "dialogue:praise:strong";
        }
        return isPraise(text) ? "dialogue:praise:mild" : "dialogue:praise:none";
    }

    public static EmotionState onPraiseDetected(EmotionState currentEmotion) {
        EmotionState resolved = currentEmotion == null ? EmotionState.CALM : currentEmotion;
        return switch (resolved) {
            case SAD, BORED, TIRED -> EmotionState.HAPPY;
            case ALERT, AFRAID -> EmotionState.CALM;
            default -> EmotionState.HAPPY;
        };
    }

    public static String getPraiseResponse(SocialStyle style) {
        return getPraiseResponse(style, "formal", 0);
    }

    public static String getPraiseResponse(SocialStyle style, String dialogueToneCode, int trust) {
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        String toneSuffix = normalizeTone(dialogueToneCode);
        String base = ResponseTemplateLoader.getWithStyle(
            RESPONSE_KEY,
            ResponseTemplateLoader.get(RESPONSE_KEY, "dialogue:praise:response"),
            resolvedStyle
        );
        String styleToneKey = RESPONSE_KEY + "." + resolvedStyle.promptKey() + "." + toneSuffix;
        if (ResponseTemplateLoader.hasKey(styleToneKey)) {
            return ResponseTemplateLoader.get(styleToneKey, base);
        }
        String styled = ResponseTemplateLoader.get(RESPONSE_KEY + "." + resolvedStyle.promptKey(), base);
        String toned = ResponseTemplateLoader.get(RESPONSE_KEY + "." + toneSuffix, styled);
        return ResponseTemplateLoader.getWithRelation(RESPONSE_KEY, toned, trust);
    }

    private static boolean containsAny(String text, List<String> markers) {
        return markers.stream().anyMatch(text::contains);
    }

    private static String normalizeTone(String dialogueToneCode) {
        String normalized = dialogueToneCode == null ? "" : dialogueToneCode.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "intimate" -> "intimate";
            case "casual" -> "casual";
            case "formal", "polite" -> "formal";
            default -> "formal";
        };
    }
}
