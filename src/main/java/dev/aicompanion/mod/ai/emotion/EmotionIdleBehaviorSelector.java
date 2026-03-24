package dev.aicompanion.mod.ai.emotion;

public final class EmotionIdleBehaviorSelector {
    static final String IDLE_HAPPY_BEHAVIOR = "idle.wander_hum";
    static final String IDLE_SAD_BEHAVIOR = "idle.sit_quiet";
    static final String IDLE_BORED_BEHAVIOR = "idle.explore";
    static final String IDLE_TIRED_BEHAVIOR = "idle.rest";
    static final int IDLE_DURATION_HAPPY = 400;
    static final int IDLE_DURATION_SAD = 800;
    static final int IDLE_DURATION_BORED = 200;

    public String selectIdleBehavior(EmotionState emotion) {
        return switch (emotion == null ? EmotionState.CALM : emotion) {
            case HAPPY -> IDLE_HAPPY_BEHAVIOR;
            case SAD -> IDLE_SAD_BEHAVIOR;
            case BORED -> IDLE_BORED_BEHAVIOR;
            case TIRED -> IDLE_TIRED_BEHAVIOR;
            case AFRAID, ALERT -> "idle.watchful";
            default -> "idle.neutral";
        };
    }

    public int getIdleBehaviorDuration(EmotionState emotion) {
        return switch (emotion == null ? EmotionState.CALM : emotion) {
            case HAPPY -> IDLE_DURATION_HAPPY;
            case SAD -> IDLE_DURATION_SAD;
            case BORED -> IDLE_DURATION_BORED;
            case TIRED -> 1000;
            default -> 300;
        };
    }
}
