package dev.aicompanion.mod.relationship;

import dev.aicompanion.mod.AiCompanionMod;

/**
 * Emotional support for the player.
 * Detects player death, long absence, low health, and idle states,
 * then provides comfort, welcome back, encouragement, or activity suggestions.
 */
public final class EmotionalSupportSystem {
    private static final long ABSENCE_THRESHOLD_TICKS = 12000L; // 10 minutes
    private static final float LOW_HEALTH_THRESHOLD = 6.0f; // 3 hearts
    private static final int IDLE_THRESHOLD_TICKS = 2400; // 2 minutes
    private static final int SUPPORT_COOLDOWN = 600; // 30 seconds

    private long lastPlayerSeenTick = -1;
    private int idleTicks;
    private int cooldown;
    private boolean deathComfortGiven;

    public String onPlayerDeath() {
        try {
            if (deathComfortGiven) return "support:death:already_comforted";
            deathComfortGiven = true;
            cooldown = SUPPORT_COOLDOWN;
            return "support:death:comfort";
        } catch (Exception e) {
            return "support:error:" + e.getMessage();
        }
    }

    public String onPlayerRespawn() {
        try {
            deathComfortGiven = false;
            return "support:respawn:welcome_back";
        } catch (Exception e) {
            return "support:error:" + e.getMessage();
        }
    }

    public String checkAbsence(long currentTick) {
        try {
            if (lastPlayerSeenTick < 0) {
                lastPlayerSeenTick = currentTick;
                return "support:first_seen";
            }
            long elapsed = currentTick - lastPlayerSeenTick;
            if (elapsed > ABSENCE_THRESHOLD_TICKS) {
                lastPlayerSeenTick = currentTick;
                return "support:absence:welcome_back:ticks=" + elapsed;
            }
            lastPlayerSeenTick = currentTick;
            return "support:present";
        } catch (Exception e) {
            return "support:error:" + e.getMessage();
        }
    }

    public String checkHealth(float playerHealth) {
        try {
            if (cooldown > 0) return "support:cooldown";
            if (playerHealth <= LOW_HEALTH_THRESHOLD && playerHealth > 0) {
                cooldown = SUPPORT_COOLDOWN;
                return "support:low_health:encourage";
            }
            return "support:health_ok";
        } catch (Exception e) {
            return "support:error:" + e.getMessage();
        }
    }

    public String checkIdle(boolean playerMoving) {
        try {
            if (playerMoving) {
                idleTicks = 0;
                return "support:active";
            }
            idleTicks++;
            if (idleTicks >= IDLE_THRESHOLD_TICKS && cooldown <= 0) {
                idleTicks = 0;
                cooldown = SUPPORT_COOLDOWN;
                return "support:idle:suggest_activity";
            }
            return "support:idle:waiting";
        } catch (Exception e) {
            return "support:error:" + e.getMessage();
        }
    }

    public void tick() {
        try {
            if (cooldown > 0) cooldown--;
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[EmotionalSupportSystem] Swallowed exception", ignored);
        }
    }

    public String statusCode() {
        return "support:idle=" + idleTicks + ":cooldown=" + cooldown;
    }
}
