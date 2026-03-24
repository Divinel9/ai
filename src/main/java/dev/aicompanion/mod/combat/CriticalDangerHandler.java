package dev.aicompanion.mod.combat;

public final class CriticalDangerHandler {
    static final double CRITICAL_HEALTH_PCT = 0.10D;
    static final double CREEPER_CRITICAL_RANGE = 3.0D;
    static final String NEAR_DEATH_CODE = "combat.near_death";
    static final double NEAR_DEATH_THRESHOLD = 0.05D;
    private static final float DANGER_HEALTH_THRESHOLD = 0.20F;
    private static final int CROWD_PRESSURE_HOSTILES = 3;
    private static final int OVERWHELMED_HOSTILES = 5;
    private static final String CRITICAL_EVADE_CODE = "combat.critical_evade";
    private static final String CRITICAL_RETREAT_CODE = "combat.critical_retreat";
    private static final String CRITICAL_ESCAPE_CODE = "combat.critical_escape";
    private static final String CRITICAL_HOLD_CODE = "combat.critical_hold";

    public boolean isCriticalDanger(float healthPct, boolean creeperFusingNearby) {
        return healthPct < CRITICAL_HEALTH_PCT || creeperFusingNearby;
    }

    public String emitCriticalDangerCode() {
        return "combat:critical_danger:forced_retreat";
    }

    public String emitNearDeathStatus(double healthPct, int remainingEnemies) {
        return healthPct <= NEAR_DEATH_THRESHOLD ? NEAR_DEATH_CODE + ":remaining=" + remainingEnemies : "combat.near_death.none";
    }

    public String handleCriticalDanger(float health, int nearbyHostiles, boolean hasEscapeRoute) {
        if (health <= DANGER_HEALTH_THRESHOLD && nearbyHostiles >= OVERWHELMED_HOSTILES) {
            return hasEscapeRoute ? CRITICAL_ESCAPE_CODE : CRITICAL_RETREAT_CODE;
        }
        if (health <= DANGER_HEALTH_THRESHOLD && nearbyHostiles >= CROWD_PRESSURE_HOSTILES) {
            return hasEscapeRoute ? CRITICAL_EVADE_CODE : CRITICAL_RETREAT_CODE;
        }
        if (health <= DANGER_HEALTH_THRESHOLD) {
            return hasEscapeRoute ? CRITICAL_RETREAT_CODE : CRITICAL_HOLD_CODE;
        }
        return CRITICAL_HOLD_CODE;
    }
}
