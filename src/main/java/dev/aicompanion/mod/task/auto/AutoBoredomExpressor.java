package dev.aicompanion.mod.task.auto;

import java.util.Optional;

public final class AutoBoredomExpressor {
    public static final int BOREDOM_IDLE_THRESHOLD_TICKS = 2400;
    private static final float HIGH_CURIOSITY_THRESHOLD = 0.7f;
    private static final String BOREDOM_PREFIX = "autonomy:boredom";

    public Optional<String> expressBoredom(long idleTicks, float curiosityLevel) {
        if (idleTicks < BOREDOM_IDLE_THRESHOLD_TICKS) {
            return Optional.empty();
        }
        float clampedCuriosity = Math.max(0.0f, Math.min(1.0f, curiosityLevel));
        String level = clampedCuriosity >= HIGH_CURIOSITY_THRESHOLD ? "high" : "mild";
        return Optional.of(BOREDOM_PREFIX + ":level=" + level + ":idle=" + idleTicks);
    }
}
