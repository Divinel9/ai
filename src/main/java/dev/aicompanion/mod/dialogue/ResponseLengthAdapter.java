package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.dialogue.context.EmotionExpressionDetector;

public final class ResponseLengthAdapter {
    public static final int SHORT_MAX_CHARS = 20;
    public static final int MEDIUM_MAX_CHARS = 50;
    public static final int LONG_MAX_CHARS = 100;
    public static final int COMBAT_MAX_RESPONSE_CHARS = 15;

    public ResponseLength getTargetLength(
        ConversationStateMachine.ConversationState state,
        EmotionExpressionDetector.PlayerTone tone,
        double trustLevel
    ) {
        if (tone == EmotionExpressionDetector.PlayerTone.URGENT) {
            return ResponseLength.SHORT;
        }
        if (state == ConversationStateMachine.ConversationState.GREETING || trustLevel >= 80.0D) {
            return ResponseLength.LONG;
        }
        if (state == ConversationStateMachine.ConversationState.CLARIFYING) {
            return ResponseLength.MEDIUM;
        }
        return ResponseLength.SHORT;
    }

    public ResponseLength forceShortInCombat(boolean isInCombat) {
        return isInCombat ? ResponseLength.SHORT : ResponseLength.MEDIUM;
    }

    public String adaptLength(String response, SocialStyle style) {
        String text = response == null ? "" : response.trim();
        if (text.isBlank()) {
            return "";
        }
        double multiplier = new SocialStyleDialogueIntegrator().adjustResponseLength(style);
        int targetLength = (int) Math.round(MEDIUM_MAX_CHARS * Math.max(0.3D, multiplier));
        return trimStructuredResponse(text, targetLength);
    }

    public String adaptLengthForEmotion(String response, EmotionState emotion) {
        String text = response == null ? "" : response.trim();
        if (text.isBlank()) {
            return "";
        }
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        int targetLength = switch (resolved) {
            case ALERT, AFRAID -> SHORT_MAX_CHARS;
            case HAPPY, EXCITED -> LONG_MAX_CHARS;
            default -> MEDIUM_MAX_CHARS;
        };
        return trimStructuredResponse(text, targetLength);
    }

    private String trimStructuredResponse(String text, int targetLength) {
        if (text == null || text.isBlank()) {
            return "";
        }
        int boundedTarget = Math.max(1, targetLength);
        if (text.length() <= boundedTarget) {
            return text;
        }
        if (!text.contains("|")) {
            return text.substring(0, boundedTarget).trim();
        }
        String[] segments = text.split("\\|");
        StringBuilder builder = new StringBuilder();
        for (String rawSegment : segments) {
            String segment = rawSegment == null ? "" : rawSegment.trim();
            if (segment.isBlank()) {
                continue;
            }
            int projectedLength = builder.isEmpty()
                ? segment.length()
                : builder.length() + 1 + segment.length();
            if (projectedLength > boundedTarget) {
                if (builder.isEmpty()) {
                    return segment;
                }
                break;
            }
            if (!builder.isEmpty()) {
                builder.append('|');
            }
            builder.append(segment);
        }
        return builder.isEmpty() ? text.substring(0, boundedTarget).trim() : builder.toString();
    }

    public enum ResponseLength {
        SHORT,
        MEDIUM,
        LONG
    }
}
