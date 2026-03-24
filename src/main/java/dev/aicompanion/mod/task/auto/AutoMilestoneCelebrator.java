package dev.aicompanion.mod.task.auto;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class AutoMilestoneCelebrator {
    public static final int CELEBRATION_COOLDOWN_TICKS = 1200;
    private static final String CELEBRATION_PREFIX = "milestone";
    private final Map<String, Long> lastCelebrationTickByMilestone = new HashMap<>();

    public Optional<String> celebrate(String milestoneType, int value) {
        return celebrate(milestoneType, value, 0L);
    }

    Optional<String> celebrate(String milestoneType, int value, long gameTick) {
        String normalizedType = normalizeMilestone(milestoneType);
        if (normalizedType.isBlank() || value <= 0 || isCoolingDown(normalizedType, gameTick)) {
            return Optional.empty();
        }
        lastCelebrationTickByMilestone.put(normalizedType, gameTick);
        return Optional.of(CELEBRATION_PREFIX + ":" + normalizedType + ":value=" + value);
    }

    private boolean isCoolingDown(String milestoneType, long gameTick) {
        long lastTick = lastCelebrationTickByMilestone.getOrDefault(milestoneType, Long.MIN_VALUE / 4L);
        return gameTick - lastTick < CELEBRATION_COOLDOWN_TICKS;
    }

    private static String normalizeMilestone(String milestoneType) {
        return milestoneType == null ? "" : milestoneType.trim().toLowerCase(Locale.ROOT);
    }
}
