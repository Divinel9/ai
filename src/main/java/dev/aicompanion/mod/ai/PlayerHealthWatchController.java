package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * 플레이어 체력 감시. 체력 낮으면 경고, 회복되면 안도.
 */
public final class PlayerHealthWatchController {
    private static final float LOW_HEALTH_THRESHOLD = 8.0F;
    private static final float RECOVERED_THRESHOLD = 16.0F;
    private static final int COOLDOWN = 200;

    private boolean warnedLowHealth;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) {
            this.cooldown--;
            return;
        }

        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) return;

        float health = owner.getHealth();

        if (health <= LOW_HEALTH_THRESHOLD && !this.warnedLowHealth) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "player:health_low:" + (int) health);
            this.warnedLowHealth = true;
            this.cooldown = COOLDOWN;
        } else if (health >= RECOVERED_THRESHOLD && this.warnedLowHealth) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("player:health_recovered");
            this.warnedLowHealth = false;
            this.cooldown = COOLDOWN;
        }
    }
}
