package dev.aicompanion.mod.observation.player;

import java.util.List;
import net.minecraft.entity.player.PlayerEntity;

public final class PlayerFatigueInferrer {
    public static final float FATIGUE_HIGH_THRESHOLD = 0.7f;
    private static final long LONG_SESSION_TICKS = 72000L;
    private static final double HEALTH_WEIGHT = 0.25D;
    private static final double DEATH_WEIGHT = 0.20D;
    private static final double HUNGER_WEIGHT = 0.15D;
    private static final double REST_THRESHOLD = 0.65D;

    public float inferFatigue(PlayerEntity player, long sessionTicks) {
        int repeatedActions = player == null ? 0 : player.age / 200;
        return inferFatigue(sessionTicks, repeatedActions, player == null ? 0 : Math.max(0, player.getHungerManager().getFoodLevel() - 10));
    }

    static float inferFatigue(long sessionTicks, int repeatedActions, int recoveryBonus) {
        float sessionFactor = Math.min(1.0F, Math.max(0L, sessionTicks) / (float) LONG_SESSION_TICKS);
        float repetitionFactor = Math.min(1.0F, Math.max(0, repeatedActions) / 20.0F);
        float recoveryFactor = Math.max(0.0F, 1.0F - (Math.max(0, recoveryBonus) / 10.0F));
        return Math.max(0.0F, Math.min(1.0F, (sessionFactor * 0.5F) + (repetitionFactor * 0.4F) + (recoveryFactor * 0.1F)));
    }

    public double inferFatigue(long playTimeTicks, int recentDeaths, double health, int foodLevel) {
        double sessionFactor = Math.min(1.0D, Math.max(0L, playTimeTicks) / (double) LONG_SESSION_TICKS);
        double deathFactor = Math.min(1.0D, Math.max(0, recentDeaths) / 5.0D);
        double healthFactor = 1.0D - Math.max(0.0D, Math.min(1.0D, health / 20.0D));
        double hungerFactor = 1.0D - Math.max(0.0D, Math.min(1.0D, Math.max(0, foodLevel) / 20.0D));
        return Math.max(0.0D, Math.min(1.0D,
            (sessionFactor * 0.40D)
                + (deathFactor * DEATH_WEIGHT)
                + (healthFactor * HEALTH_WEIGHT)
                + (hungerFactor * HUNGER_WEIGHT)));
    }

    public String getFatigueLevel(double fatigueScore) {
        if (fatigueScore >= 0.85D) {
            return "observation:player_fatigue:level=exhausted";
        }
        if (fatigueScore >= FATIGUE_HIGH_THRESHOLD) {
            return "observation:player_fatigue:level=tired";
        }
        if (fatigueScore >= 0.35D) {
            return "observation:player_fatigue:level=normal";
        }
        return "observation:player_fatigue:level=fresh";
    }

    public boolean shouldSuggestRest(double fatigue) {
        return fatigue >= REST_THRESHOLD;
    }
}
