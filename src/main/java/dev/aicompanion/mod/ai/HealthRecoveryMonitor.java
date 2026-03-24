package dev.aicompanion.mod.ai;
import dev.aicompanion.mod.entity.CompanionEntity;
public final class HealthRecoveryMonitor {
    private static final int CHECK_INTERVAL = 100;
    private float lastHealth;
    private int cooldown;
    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        this.cooldown = CHECK_INTERVAL;
        float current = companion.getHealth();
        if (current > this.lastHealth + 4.0F && this.lastHealth > 0) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("status:health_recovering:" + (int) current);
        }
        this.lastHealth = current;
    }
}
