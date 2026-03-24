package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class DamageTakenReactor {
    private static final int COOLDOWN_TICKS = 60;
    private int cooldown;
    private float lastHealth;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        float current = companion.getHealth();
        if (this.lastHealth > 0 && current < this.lastHealth) {
            float damage = this.lastHealth - current;
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "reaction:damage_taken:amount=" + (int) damage);
            this.cooldown = COOLDOWN_TICKS;
        }
        this.lastHealth = current;
    }
}
