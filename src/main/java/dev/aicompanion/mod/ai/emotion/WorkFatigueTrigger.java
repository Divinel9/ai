package dev.aicompanion.mod.ai.emotion;

import java.util.Optional;

public final class WorkFatigueTrigger {
    static final long WORK_FATIGUE_TICKS = 600L;

    public Optional<EmotionState> evaluate(long continuousWorkTicks) {
        return checkWorkFatigue(continuousWorkTicks);
    }

    public Optional<EmotionState> checkWorkFatigue(long continuousWorkTicks) {
        return continuousWorkTicks >= WORK_FATIGUE_TICKS ? Optional.of(EmotionState.TIRED) : Optional.empty();
    }

    public boolean isFatigued(long continuousWorkTicks) {
        return continuousWorkTicks >= WORK_FATIGUE_TICKS;
    }
}
