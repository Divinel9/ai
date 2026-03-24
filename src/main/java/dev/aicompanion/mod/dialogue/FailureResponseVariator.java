package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public final class FailureResponseVariator {
    static final List<String> FAILURE_CODES = List.of(
        "dialogue:failure:variant_1",
        "dialogue:failure:variant_2",
        "dialogue:failure:variant_3",
        "dialogue:failure:variant_4",
        "dialogue:failure:variant_5"
    );
    private int lastUsedIndex = -1;

    public String selectVariant(Random random) {
        Random safeRandom = random == null ? new Random(0L) : random;
        int next = safeRandom.nextInt(FAILURE_CODES.size());
        if (FAILURE_CODES.size() > 1 && next == this.lastUsedIndex) {
            next = (next + 1) % FAILURE_CODES.size();
        }
        this.lastUsedIndex = next;
        return FAILURE_CODES.get(next);
    }

    public int getVariantCount() {
        return FAILURE_CODES.size();
    }

    public String getFailureResponse(String taskType, EmotionState emotion, SocialStyle style) {
        return getFailureResponse(taskType, emotion, style, "formal", 0);
    }

    public String getFailureResponse(String taskType, EmotionState emotion, SocialStyle style, String dialogueToneCode, int trustLevel) {
        String normalizedTask = taskType == null ? "" : taskType.trim().toLowerCase();
        String key = resolveFailureKey(normalizedTask);
        String fallback = selectVariant(new Random(normalizedTask.hashCode()));
        String emotionalKey = resolveEmotionalFailureKey(emotion, style);
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        String toneSuffix = normalizeTone(dialogueToneCode);
        String response = ResponseTemplateLoader.getWithStyle(
            emotionalKey,
            ResponseTemplateLoader.get(key, fallback),
            resolvedStyle
        );
        String toneKey = key + "." + toneSuffix;
        if (ResponseTemplateLoader.hasKey(toneKey)) {
            response = ResponseTemplateLoader.get(toneKey, response);
        }
        response = ResponseTemplateLoader.getWithRelation(key, response, trustLevel);
        if (resolvedStyle == SocialStyle.PLAYFUL && emotion == EmotionState.SAD) {
            String selfDeprecating = new HumorInjector().selectSelfDeprecatingHumor("fail:" + normalizedTask);
            return selfDeprecating.isBlank() ? response : response + " " + selfDeprecating;
        }
        if (resolvedStyle == SocialStyle.FAITHFUL && (emotion == EmotionState.ALERT || emotion == EmotionState.AFRAID)) {
            return joinNonBlank(response, AlternativeSuggestionEngine.suggestAlternative(normalizedTask, emotion, resolvedStyle));
        }
        return response;
    }

    private String resolveEmotionalFailureKey(EmotionState emotion, SocialStyle style) {
        EmotionState resolvedEmotion = emotion == null ? EmotionState.CALM : emotion;
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        if (resolvedEmotion == EmotionState.SAD && resolvedStyle == SocialStyle.PLAYFUL) {
            return "failure.sad.playful";
        }
        if ((resolvedEmotion == EmotionState.ALERT || resolvedEmotion == EmotionState.AFRAID) && resolvedStyle == SocialStyle.FAITHFUL) {
            return "failure.alert.faithful";
        }
        return resolveFailureKey("");
    }

    private String resolveFailureKey(String normalizedTask) {
        if (normalizedTask.contains("combat")) {
            return "failure_combat";
        }
        if (normalizedTask.contains("path") || normalizedTask.contains("move")) {
            return "failure_pathfinding";
        }
        return "failure_general";
    }

    private String joinNonBlank(String... parts) {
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
