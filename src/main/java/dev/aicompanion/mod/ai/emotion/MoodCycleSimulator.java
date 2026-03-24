package dev.aicompanion.mod.ai.emotion;

public final class MoodCycleSimulator {
    static final long MORNING_START = 0L;
    static final long NOON_START = 6000L;
    static final long EVENING_START = 12000L;
    static final long NIGHT_START = 13000L;
    static final long TRANSITION_DURATION_TICKS = 600L;

    public EmotionState getBaselineMood(long worldTimeTicks) {
        long normalized = Math.floorMod(worldTimeTicks, 24000L);
        if (normalized >= NIGHT_START) {
            return EmotionState.AFRAID;
        }
        if (normalized >= EVENING_START) {
            return EmotionState.TIRED;
        }
        if (normalized >= NOON_START) {
            return EmotionState.HAPPY;
        }
        return EmotionState.CALM;
    }

    public EmotionState blendMoodTransition(EmotionState from, EmotionState to, double progress) {
        if (progress <= 0.0D) {
            return from == null ? EmotionState.CALM : from;
        }
        if (progress >= 1.0D) {
            return to == null ? EmotionState.CALM : to;
        }
        EmotionState left = from == null ? EmotionState.CALM : from;
        EmotionState right = to == null ? EmotionState.CALM : to;
        return progress >= 0.5D ? right : left;
    }
}
