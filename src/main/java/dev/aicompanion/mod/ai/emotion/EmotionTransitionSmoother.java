package dev.aicompanion.mod.ai.emotion;

public final class EmotionTransitionSmoother {
    static final long MIN_TRANSITION_TICKS = 40L;
    static final long MAX_TRANSITION_TICKS = 200L;
    static final String EMERGENCY_EMOTIONS = "AFRAID";

    public EmotionState smoothTransition(EmotionState current, EmotionState target, long elapsedTicks) {
        EmotionState resolvedCurrent = current == null ? EmotionState.CALM : current;
        EmotionState resolvedTarget = target == null ? EmotionState.CALM : target;
        if (isEmergencyTransition(resolvedTarget) || elapsedTicks >= MIN_TRANSITION_TICKS) {
            return resolvedTarget;
        }
        return resolvedCurrent;
    }

    public boolean isEmergencyTransition(EmotionState target) {
        return target == EmotionState.AFRAID;
    }
}
