package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.network.ServerPlayerEntity;

public final class SurvivalHealthMonitor {
    private static final float CRITICAL_HEALTH_PCT = 0.15F;
    private static final float LOW_HEALTH_PCT = 0.35F;
    private static final int TICK_INTERVAL = 10;
    private static final int TREND_SAMPLES = 5;
    private final float[] healthHistory = new float[TREND_SAMPLES];
    private int historyIndex;
    private int tickCounter;

    public String tick(CompanionEntity companion) {
        try {
            this.tickCounter++;
            if (this.tickCounter % TICK_INTERVAL != 0) {
                return "health:skip";
            }

            float maxHealth = companion.getMaxHealth();
            if (maxHealth <= 0.0F) {
                return "health:invalid";
            }
            float health = companion.getHealth();
            float healthPct = health / maxHealth;

            this.healthHistory[this.historyIndex % TREND_SAMPLES] = healthPct;
            this.historyIndex++;

            String trend = computeTrend();

            if (companion.hasStatusEffect(StatusEffects.POISON) || companion.hasStatusEffect(StatusEffects.WITHER)) {
                return "health:negative_effect:suggest_milk:" + trend;
            }

            if (healthPct <= CRITICAL_HEALTH_PCT) {
                return "health:critical:retreat:" + trend;
            }

            if (healthPct <= LOW_HEALTH_PCT) {
                ServerPlayerEntity owner = companion.getOwnerPlayer();
                if (owner != null) {
                    return "health:low:warn_owner:" + trend;
                }
                return "health:low:" + trend;
            }

            return "health:ok:" + (int) (healthPct * 100) + ":" + trend;
        } catch (Exception e) {
            return "health:error";
        }
    }

    private String computeTrend() {
        if (this.historyIndex < 2) return "stable";
        int filled = Math.min(this.historyIndex, TREND_SAMPLES);
        float first = this.healthHistory[(this.historyIndex - filled) % TREND_SAMPLES];
        float last = this.healthHistory[(this.historyIndex - 1) % TREND_SAMPLES];
        float diff = last - first;
        if (diff > 0.05F) return "rising";
        if (diff < -0.05F) return "falling";
        return "stable";
    }

    public boolean isCritical(CompanionEntity companion) {
        float maxHealth = companion.getMaxHealth();
        return maxHealth > 0 && companion.getHealth() / maxHealth <= CRITICAL_HEALTH_PCT;
    }
}
