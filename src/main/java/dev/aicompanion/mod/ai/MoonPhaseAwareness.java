package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Moon phase tracking: full moon hostile spawn warning, adjust patrol frequency,
 * comment on beautiful moon.
 */
public final class MoonPhaseAwareness {
    private static final int CHECK_INTERVAL = 600;
    private static final int FULL_MOON_PHASE = 0;
    private static final long MOONRISE_TIME = 13000L;

    private int cooldown;
    private int lastPhase = -1;
    private boolean moonriseAnnounced;

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) { this.cooldown--; return; }
            this.cooldown = CHECK_INTERVAL;

            int phase = companion.getWorld().getMoonPhase();
            long timeOfDay = companion.getWorld().getTimeOfDay() % 24000L;

            if (phase != this.lastPhase && this.lastPhase >= 0) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "moon:phase_changed:" + phase);
            }

            if (phase == FULL_MOON_PHASE) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "alert:full_moon:hostile_spawn_increase");
            }

            if (timeOfDay >= MOONRISE_TIME && timeOfDay < MOONRISE_TIME + 300 && !this.moonriseAnnounced) {
                if (phase == FULL_MOON_PHASE) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "observation:beautiful_full_moon");
                } else {
                    companion.getBehaviorSettings().setLastWorkCycleSummary(
                        "observation:moonrise:phase=" + phase);
                }
                this.moonriseAnnounced = true;
            } else if (timeOfDay < MOONRISE_TIME) {
                this.moonriseAnnounced = false;
            }

            this.lastPhase = phase;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[MoonPhaseAwareness] Swallowed exception", e); // Silently recover
        }
    }

    public int getCurrentPhase() {
        return this.lastPhase;
    }

    public boolean isFullMoon() {
        return this.lastPhase == FULL_MOON_PHASE;
    }
}
