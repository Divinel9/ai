package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.Locale;

public final class CommandConfirmationGenerator {
    static final String CONFIRM_CODE = "nlu.confirm";
    static final double CONFIRM_THRESHOLD = 0.6D;
    private static final String CONFIRM_LEVEL_LOW = "low";
    private static final String CONFIRM_LEVEL_MEDIUM = "medium";

    public String generateConfirmation(String interpretedCommand, double confidence) {
        if (confidence >= CONFIRM_THRESHOLD) {
            return "";
        }
        return CONFIRM_CODE
            + ":command="
            + sanitize(interpretedCommand)
            + ":level="
            + (confidence < 0.4D ? CONFIRM_LEVEL_LOW : CONFIRM_LEVEL_MEDIUM);
    }

    public String generateConfirmation(String interpretedCommand, EmotionState emotion, SocialStyle style) {
        String level = emotion == EmotionState.ALERT || emotion == EmotionState.AFRAID
            ? CONFIRM_LEVEL_LOW
            : CONFIRM_LEVEL_MEDIUM;
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        EmotionState resolvedEmotion = emotion == null ? EmotionState.CALM : emotion;
        String prefix = ResponseTemplateLoader.get(
            "confirmation." + resolvedEmotion.name().toLowerCase(Locale.ROOT),
            ResponseTemplateLoader.get("confirmation." + resolvedStyle.promptKey(), ResponseTemplateLoader.get("confirmation.general", ""))
        );
        return joinNonBlank(prefix, CONFIRM_CODE)
            + ":command="
            + sanitize(interpretedCommand)
            + ":level="
            + level
            + ":emotion="
            + resolvedEmotion.name().toLowerCase(Locale.ROOT)
            + ":style="
            + resolvedStyle.promptKey();
    }

    private String sanitize(String value) {
        String normalized = value == null ? "" : value.trim();
        return normalized.replace(':', '_').replace(' ', '_');
    }

    private String joinNonBlank(String left, String right) {
        if (left == null || left.isBlank()) {
            return right == null ? "" : right;
        }
        if (right == null || right.isBlank()) {
            return left;
        }
        return left.trim() + ":" + right.trim();
    }
}
