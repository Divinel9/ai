package dev.aicompanion.mod.ai.emotion;

public final class EmotionTransitionRule {
    public TransitionDecision evaluate(
        EmotionState current,
        boolean hostileNearby,
        boolean lowHealth,
        boolean rewardEvent,
        boolean fatigued
    ) {
        EmotionState resolvedCurrent = current == null ? EmotionState.CALM : current;
        if (lowHealth) {
            return new TransitionDecision(EmotionState.AFRAID, "low_health", true);
        }
        if (hostileNearby) {
            return new TransitionDecision(EmotionState.ALERT, "hostile_nearby", true);
        }
        if (rewardEvent) {
            return new TransitionDecision(EmotionState.HAPPY, "reward", false);
        }
        if (fatigued) {
            return new TransitionDecision(EmotionState.TIRED, "fatigue", false);
        }
        return new TransitionDecision(resolvedCurrent, "steady", false);
    }

    public record TransitionDecision(EmotionState target, String reason, boolean urgent) {
    }
}
