package dev.aicompanion.mod.ai.emotion;

import java.util.Optional;

public final class IdleBoredTrigger {
    static final long IDLE_BORED_TICKS = 6000L;

    public Optional<EmotionState> evaluate(long idleTicks) {
        return checkIdleDuration(idleTicks);
    }

    public Optional<EmotionState> checkIdleDuration(long idleTicks) {
        return idleTicks >= IDLE_BORED_TICKS ? Optional.of(EmotionState.BORED) : Optional.empty();
    }

    public boolean isBored(long idleTicks) {
        return idleTicks >= IDLE_BORED_TICKS;
    }
}
