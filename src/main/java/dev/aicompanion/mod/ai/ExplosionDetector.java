package dev.aicompanion.mod.ai;
import dev.aicompanion.mod.entity.CompanionEntity;
public final class ExplosionDetector {
    private static final int COOLDOWN = 200;
    private float lastHealth;
    private int cooldown;
    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        float current = companion.getHealth();
        if (this.lastHealth - current > 6.0F && this.lastHealth > 0) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("alert:possible_explosion:damage=" + (int)(this.lastHealth - current));
            this.cooldown = COOLDOWN;
        }
        this.lastHealth = current;
    }
}
