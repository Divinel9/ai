package dev.aicompanion.mod.observation.player;

import java.util.Locale;
import java.util.Optional;

public final class PlayerBehaviorAnalyzer {
    public static final int BEHAVIOR_MIN_DURATION_TICKS = 40;
    private static final String COMBAT = "combat";
    private static final String MINING = "mining";
    private static final String FARMING = "farming";
    private static final String EXPLORING = "exploring";
    private static final String BUILDING = "building";
    private static final String IDLE = "idle";
    private String lastBehavior = IDLE;
    private long lastChangeTick;

    public String analyze(String heldItem, boolean isMoving, boolean isSneaking, boolean isSprinting) {
        return analyze(heldItem, isMoving, isSneaking, isSprinting, false, false);
    }

    public String analyze(String heldItem, boolean isMoving, boolean isSneaking, boolean isSprinting, boolean attacking, boolean usingHoe) {
        if (attacking) {
            return COMBAT;
        }
        if (usingHoe) {
            return FARMING;
        }
        if (isToolItem(heldItem) && !isMoving) {
            return MINING;
        }
        if (isMoving && isSprinting) {
            return EXPLORING;
        }
        if (isBlockItem(heldItem) && isSneaking) {
            return BUILDING;
        }
        return IDLE;
    }

    public String emitBehaviorCode(String behavior) {
        return "observation:player_behavior:state=" + (behavior == null || behavior.isBlank() ? IDLE : behavior);
    }

    public Optional<String> observe(String behavior, long currentTick) {
        String normalized = behavior == null || behavior.isBlank() ? IDLE : behavior.toLowerCase(Locale.ROOT);
        if (!normalized.equals(this.lastBehavior)) {
            this.lastBehavior = normalized;
            this.lastChangeTick = Math.max(0L, currentTick);
            return Optional.empty();
        }
        long duration = Math.max(0L, currentTick - this.lastChangeTick);
        if (duration < BEHAVIOR_MIN_DURATION_TICKS) {
            return Optional.empty();
        }
        return Optional.of("observation:player_behavior:state=" + normalized + ":duration=" + duration);
    }

    public boolean isToolItem(String item) {
        String normalized = normalize(item);
        return normalized.contains("pickaxe")
            || normalized.contains("axe")
            || normalized.contains("shovel")
            || normalized.contains("hoe");
    }

    private boolean isBlockItem(String item) {
        String normalized = normalize(item);
        return !normalized.isBlank() && !isToolItem(normalized) && !normalized.contains("sword");
    }

    private String normalize(String item) {
        return item == null ? "" : item.trim().toLowerCase(Locale.ROOT);
    }
}
