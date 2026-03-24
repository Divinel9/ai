package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class AlternativeSuggestionEngine {
    static final Map<String, String> ALTERNATIVE_MAP = Map.of(
        "mining", "gather",
        "build", "craft",
        "combat", "recover",
        "smelt", "craft"
    );

    private AlternativeSuggestionEngine() {
    }

    public static String suggestAlternative(String failedIntent) {
        String alternative = ALTERNATIVE_MAP.get(failedIntent);
        return alternative == null ? "dialogue:no_alternative" : "dialogue:suggest_alternative:" + alternative;
    }

    public static String suggestAlternative(String failedTask, EmotionState emotion, SocialStyle style) {
        String normalizedTask = failedTask == null ? "" : failedTask.trim().toLowerCase(Locale.ROOT);
        String alternativeCode = suggestAlternative(normalizedTask);
        String styleKey = resolveStyleKey(style);
        String emotionKey = resolveEmotionKey(emotion);
        String response = ResponseTemplateLoader.get(styleKey, ResponseTemplateLoader.get(emotionKey, ""));
        return joinNonBlank(response, alternativeCode);
    }

    public static List<String> suggestAlternatives(String failedIntent, boolean lowHealth, boolean inventoryFull) {
        List<String> suggestions = new ArrayList<>();
        String normalizedIntent = failedIntent == null ? "" : failedIntent;
        String alternative = ALTERNATIVE_MAP.get(normalizedIntent);
        if (alternative != null) {
            suggestions.add("dialogue:suggest_alternative:" + alternative);
        }
        if (lowHealth) {
            suggestions.add("dialogue:suggest_alternative:recover");
        }
        if (inventoryFull) {
            suggestions.add("dialogue:suggest_alternative:store_items");
        }
        if (suggestions.isEmpty()) {
            suggestions.add("dialogue:no_alternative");
        }
        return List.copyOf(suggestions);
    }

    private static String resolveStyleKey(SocialStyle style) {
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        return switch (resolvedStyle) {
            case PLAYFUL -> "alternative.playful";
            case FAITHFUL -> "alternative.faithful";
            case QUIET -> "alternative.quiet";
            case FREEBIRD -> "alternative.freebird";
            case ADAPTIVE -> "alternative.general";
        };
    }

    private static String resolveEmotionKey(EmotionState emotion) {
        EmotionState resolvedEmotion = emotion == null ? EmotionState.CALM : emotion;
        return switch (resolvedEmotion) {
            case ALERT, AFRAID -> "alternative.safe";
            case TIRED, SAD -> "alternative.careful";
            default -> "alternative.general";
        };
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
}
