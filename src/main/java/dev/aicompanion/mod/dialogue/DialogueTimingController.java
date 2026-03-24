package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;

public final class DialogueTimingController {
    public static final int BASE_RESPONSE_DELAY_TICKS = 10;
    public static final int URGENT_DELAY_TICKS = 2;
    public static final int LONG_RESPONSE_EXTRA_DELAY = 15;
    public static final double EXCITED_TIMING_MULT = 0.5D;
    public static final double TIRED_TIMING_MULT = 1.5D;
    public static final double SAD_TIMING_MULT = 1.3D;
    public static final double PLAYFUL_TIMING_MULT = 0.7D;
    public static final double QUIET_TIMING_MULT = 1.3D;

    public int calculateResponseDelay(ResponseLengthAdapter.ResponseLength length, boolean isUrgent) {
        if (isUrgent) {
            return URGENT_DELAY_TICKS;
        }
        int delay = BASE_RESPONSE_DELAY_TICKS;
        if (length == ResponseLengthAdapter.ResponseLength.LONG) {
            delay += LONG_RESPONSE_EXTRA_DELAY;
        }
        return delay;
    }

    public long adjustTimingForEmotion(long baseDelay, EmotionState emotion) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        double multiplier = switch (resolved) {
            case EXCITED -> EXCITED_TIMING_MULT;
            case TIRED -> TIRED_TIMING_MULT;
            case SAD -> SAD_TIMING_MULT;
            default -> 1.0D;
        };
        return Math.max(1L, Math.round(baseDelay * multiplier));
    }

    public long adjustTimingForStyle(long baseDelay, SocialStyle style) {
        SocialStyle resolved = style == null ? SocialStyle.ADAPTIVE : style;
        double multiplier = switch (resolved) {
            case PLAYFUL -> PLAYFUL_TIMING_MULT;
            case QUIET -> QUIET_TIMING_MULT;
            case FAITHFUL, FREEBIRD, ADAPTIVE -> 1.0D;
        };
        return Math.max(1L, Math.round(baseDelay * multiplier));
    }

    public long calculateResponseDelay(
        ResponseLengthAdapter.ResponseLength length,
        boolean isUrgent,
        EmotionState emotion,
        SocialStyle style
    ) {
        long delay = calculateResponseDelay(length, isUrgent);
        return adjustTimingForStyle(adjustTimingForEmotion(delay, emotion), style);
    }
}
