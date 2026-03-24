package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.Random;

public final class SuccessResponseVariator {
    static final String[] SUCCESS_CODES = {
        "dialogue:success:variant_1",
        "dialogue:success:variant_2",
        "dialogue:success:variant_3",
        "dialogue:success:variant_4",
        "dialogue:success:variant_5"
    };
    private int lastUsedIndex = -1;

    public String selectVariant(Random random) {
        Random safeRandom = random == null ? new Random(0L) : random;
        int next = safeRandom.nextInt(SUCCESS_CODES.length);
        if (SUCCESS_CODES.length > 1 && next == this.lastUsedIndex) {
            next = (next + 1) % SUCCESS_CODES.length;
        }
        this.lastUsedIndex = next;
        return SUCCESS_CODES[next];
    }

    public int getVariantCount() {
        return SUCCESS_CODES.length;
    }

    public String getSuccessResponse(String taskType, EmotionState emotion, SocialStyle style) {
        String normalizedTask = taskType == null ? "" : taskType.trim().toLowerCase();
        String key = resolveSuccessKey(normalizedTask);
        String fallback = selectVariant(new Random(normalizedTask.hashCode()));
        String emotionalKey = resolveEmotionalSuccessKey(emotion, style);
        String response = ResponseTemplateLoader.getWithStyle(
            emotionalKey,
            ResponseTemplateLoader.get(key, fallback),
            style == null ? SocialStyle.ADAPTIVE : style
        );
        if (style == SocialStyle.PLAYFUL && (emotion == EmotionState.HAPPY || emotion == EmotionState.EXCITED)) {
            return joinNonBlank(response, new MischiefSystem().checkExaggeration("success:" + normalizedTask).orElse(""));
        }
        if (style == SocialStyle.QUIET && emotion == EmotionState.CALM) {
            return response;
        }
        return response;
    }

    private String resolveEmotionalSuccessKey(EmotionState emotion, SocialStyle style) {
        EmotionState resolvedEmotion = emotion == null ? EmotionState.CALM : emotion;
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        if ((resolvedEmotion == EmotionState.HAPPY || resolvedEmotion == EmotionState.EXCITED) && resolvedStyle == SocialStyle.PLAYFUL) {
            return "success.happy.playful";
        }
        if (resolvedEmotion == EmotionState.CALM && resolvedStyle == SocialStyle.FAITHFUL) {
            return "success.calm.faithful";
        }
        return resolveSuccessKey("");
    }

    private String resolveSuccessKey(String normalizedTask) {
        if (normalizedTask.contains("mine") || normalizedTask.contains("dig") || normalizedTask.contains("gather")) {
            return "success_mining";
        }
        if (normalizedTask.contains("build")) {
            return "success_building";
        }
        if (normalizedTask.contains("farm") || normalizedTask.contains("harvest")) {
            return "success_farming";
        }
        if (normalizedTask.contains("combat")) {
            return "success_combat";
        }
        return "success_general";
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
}
