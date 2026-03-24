package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.List;
import java.util.Locale;

public final class CriticismDetector {
    public static final int CRITICISM_SAD_TRUST_THRESHOLD = 50;
    private static final String RESPONSE_KEY = "criticism_response";
    private static final List<String> DIRECT_CRITICISM_PHRASES = List.of(
        "왜 그렇게 못해",
        "왜 그렇게 했어",
        "왜 그랬어",
        "실망이야",
        "못했네",
        "답답하네",
        "답답해"
    );
    private static final List<String> CRITICISM_STEMS = List.of(
        "실망",
        "못했",
        "못하",
        "왜 그렇게",
        "답답",
        "엉망",
        "최악",
        "형편없"
    );

    private CriticismDetector() {
    }

    public static boolean isCriticism(String normalizedInput) {
        String text = normalizedInput == null ? "" : normalizedInput.toLowerCase(Locale.ROOT);
        return !RegistryLexicon.matchesSentimentRequestLike(text)
            && (containsAny(text, RegistryLexicon.getCriticismMarkers())
            || containsAny(text, RegistryLexicon.getStrongCriticismMarkers())
            || containsAny(text, DIRECT_CRITICISM_PHRASES)
            || containsAny(text, CRITICISM_STEMS));
    }

    public static String classifyCriticism(String normalizedInput) {
        String text = normalizedInput == null ? "" : normalizedInput.toLowerCase(Locale.ROOT);
        if (RegistryLexicon.matchesStrongCriticismKeyword(text)) {
            return "dialogue:criticism:strong";
        }
        return isCriticism(text) ? "dialogue:criticism:mild" : "dialogue:criticism:none";
    }

    public static EmotionState onCriticismDetected(EmotionState currentEmotion, int trustLevel) {
        EmotionState resolved = currentEmotion == null ? EmotionState.CALM : currentEmotion;
        if (resolved == EmotionState.AFRAID) {
            return EmotionState.ALERT;
        }
        if (trustLevel < 0) {
            return EmotionState.ALERT;
        }
        return EmotionState.SAD;
    }

    public static String getCriticismResponse(SocialStyle style, int trust) {
        return getCriticismResponse(style, trust, "formal");
    }

    public static String getCriticismResponse(SocialStyle style, int trust, String dialogueToneCode) {
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        String toneSuffix = normalizeTone(dialogueToneCode);
        String base = ResponseTemplateLoader.getWithStyle(
            RESPONSE_KEY,
            ResponseTemplateLoader.get(RESPONSE_KEY, "dialogue:criticism:response"),
            resolvedStyle
        );
        String styleToneKey = RESPONSE_KEY + "." + resolvedStyle.promptKey() + "." + toneSuffix;
        if (ResponseTemplateLoader.hasKey(styleToneKey)) {
            base = ResponseTemplateLoader.get(styleToneKey, base);
        } else {
            base = ResponseTemplateLoader.get(RESPONSE_KEY + "." + resolvedStyle.promptKey(), base);
            base = ResponseTemplateLoader.get(RESPONSE_KEY + "." + toneSuffix, base);
        }
        base = ResponseTemplateLoader.getWithRelation(RESPONSE_KEY, base, trust);
        if (resolvedStyle == SocialStyle.FREEBIRD && trust < CRITICISM_SAD_TRUST_THRESHOLD) {
            return joinNonBlank(base, ResponseTemplateLoader.get("criticism.freebird", ResponseTemplateLoader.get("criticism_response.freebird_low_trust", "")));
        }
        return base;
    }

    private static boolean containsAny(String text, List<String> markers) {
        return markers.stream().anyMatch(text::contains);
    }

    private static String joinNonBlank(String... parts) {
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part == null || part.isBlank()) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(' ');
            }
            builder.append(part.trim());
        }
        return builder.toString();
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
