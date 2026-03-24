package dev.aicompanion.mod.dialogue;

import java.util.Optional;

public final class PlayerHealthObserver {
    static final double LOW_HEALTH_THRESHOLD = 0.30D;
    static final double CRITICAL_HEALTH_THRESHOLD = 0.15D;
    static final int COOLDOWN_TICKS = 200;

    private long lastWarningTick = Long.MIN_VALUE;

    public Optional<String> checkHealth(float currentHealth, float maxHealth) {
        double ratio = maxHealth <= 0.0F ? 1.0D : currentHealth / maxHealth;
        if (ratio <= CRITICAL_HEALTH_THRESHOLD) return Optional.of("dialogue:player_health_critical");
        if (ratio <= LOW_HEALTH_THRESHOLD) return Optional.of("dialogue:player_health_low");
        return Optional.empty();
    }

    public boolean isOnCooldown(long currentTick) {
        return currentTick - this.lastWarningTick < COOLDOWN_TICKS;
    }

    public void resetCooldown(long currentTick) {
        this.lastWarningTick = currentTick;
    }
}
