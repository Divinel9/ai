package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.ai.emotion.EmotionState;

public final class VoiceGreetingSelector {
    private static final long LONG_ABSENCE_TICKS = 24000L;
    private static final long MORNING_END = 6000L;
    private static final long EVENING_START = 12000L;
    private static final long EVENING_END = 18000L;
    private static final int HIGH_FAMILIARITY = 50;

    private VoiceGreetingSelector() {
    }

    public static String selectGreeting(long timeOfDay, EmotionState emotionState, int familiarity, long lastSeenTicksAgo) {
        if (lastSeenTicksAgo > LONG_ABSENCE_TICKS) {
            return familiarity >= HIGH_FAMILIARITY ? "voice:greeting:reunion_close" : "voice:greeting:reunion";
        }
        if (emotionState == EmotionState.ALERT || emotionState == EmotionState.AFRAID) {
            return "voice:greeting:post_combat";
        }
        long daytime = Math.floorMod(timeOfDay, 24000L);
        if (daytime <= MORNING_END) {
            return "voice:greeting:morning";
        }
        if (daytime >= EVENING_START && daytime <= EVENING_END) {
            return "voice:greeting:evening";
        }
        if (emotionState == EmotionState.HAPPY && familiarity >= HIGH_FAMILIARITY) {
            return "voice:greeting:happy_friend";
        }
        return "voice:greeting:general";
    }
}
