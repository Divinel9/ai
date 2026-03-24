package dev.aicompanion.mod.ai.emotion;

import java.util.Optional;

public final class HealthEmotionTrigger {
    static final double LOW_HEALTH_THRESHOLD = 0.3D;
    static final double RECOVERY_THRESHOLD = 0.8D;
    static final int RECOVERY_HAPPY_DURATION = 600;

    public Optional<EmotionState> evaluate(double healthPct) {
        return checkLowHealth((float) healthPct).map(EmotionTransition::state);
    }

    public Optional<EmotionTransition> checkLowHealth(float healthPercent) {
        return healthPercent < LOW_HEALTH_THRESHOLD
            ? Optional.of(new EmotionTransition(EmotionState.AFRAID, EmotionState.AFRAID.getDurationTicks()))
            : Optional.empty();
    }

    public Optional<EmotionTransition> checkHealthRecovery(float healthPercent) {
        return healthPercent >= RECOVERY_THRESHOLD
            ? Optional.of(new EmotionTransition(EmotionState.HAPPY, RECOVERY_HAPPY_DURATION))
            : Optional.empty();
    }

    public Optional<EmotionTransition> evaluateTransition(float healthPercent) {
        return checkLowHealth(healthPercent).or(() -> checkHealthRecovery(healthPercent));
    }

    public record EmotionTransition(EmotionState state, int durationTicks) {}
}
