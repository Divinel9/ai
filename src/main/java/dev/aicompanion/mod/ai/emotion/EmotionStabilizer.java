package dev.aicompanion.mod.ai.emotion;

import java.util.Optional;

public final class EmotionStabilizer {
    static final int PROXIMITY_THRESHOLD = 8;
    static final long NEAR_PLAYER_CALM_TICKS = 2400L;
    static final long CALM_MIN_DURATION = 60L;
    private long nearPlayerStartTick = -1L;

    public Optional<EmotionState> tick(double distanceToPlayer, long currentTick) {
        if (distanceToPlayer > PROXIMITY_THRESHOLD) {
            reset();
            return Optional.empty();
        }
        if (this.nearPlayerStartTick < 0L) {
            this.nearPlayerStartTick = currentTick;
            return Optional.empty();
        }
        return currentTick - this.nearPlayerStartTick >= NEAR_PLAYER_CALM_TICKS
            ? Optional.of(EmotionState.CALM)
            : Optional.empty();
    }

    public Optional<EmotionState> checkPlayerProximityCalm(long nearPlayerTicks) {
        return nearPlayerTicks >= NEAR_PLAYER_CALM_TICKS ? Optional.of(EmotionState.CALM) : Optional.empty();
    }

    public boolean enforceCalmMinDuration(long ticksSinceCalm) {
        return ticksSinceCalm >= CALM_MIN_DURATION;
    }

    public void reset() {
        this.nearPlayerStartTick = -1L;
    }
}
