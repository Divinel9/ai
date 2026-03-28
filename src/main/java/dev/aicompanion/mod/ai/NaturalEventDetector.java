package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Detect natural events: sunrise/sunset, first snow, rain start/stop, full moon rise.
 * Emit status codes.
 */
public final class NaturalEventDetector {
    private static final long SUNRISE_START = 23000L;
    private static final long SUNRISE_END = 24000L;
    private static final long SUNSET_START = 11500L;
    private static final long SUNSET_END = 12500L;
    private static final long MOONRISE_TIME = 13000L;
    private static final int COOLDOWN = 600;

    private int cooldown;
    private boolean sunriseAnnounced;
    private boolean sunsetAnnounced;
    private boolean wasRaining;
    private boolean firstSnowDetected;
    private boolean fullMoonAnnounced;
    private int lastMoonPhase = -1;

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) { this.cooldown--; return; }

            long timeOfDay = companion.getWorld().getTimeOfDay() % 24000L;

            if (timeOfDay >= SUNRISE_START && !this.sunriseAnnounced) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("event:sunrise");
                this.sunriseAnnounced = true;
                this.sunsetAnnounced = false;
                this.cooldown = COOLDOWN;
                return;
            }

            if (timeOfDay >= SUNSET_START && timeOfDay <= SUNSET_END && !this.sunsetAnnounced) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("event:sunset");
                this.sunsetAnnounced = true;
                this.sunriseAnnounced = false;
                this.cooldown = COOLDOWN;
                return;
            }

            boolean raining = companion.getWorld().isRaining();
            if (raining && !this.wasRaining) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("event:rain_start");
                this.cooldown = COOLDOWN;
            } else if (!raining && this.wasRaining) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("event:rain_stop");
                this.cooldown = COOLDOWN;
            }
            this.wasRaining = raining;

            if (companion.getWorld().isSkyVisible(companion.getBlockPos())
                && companion.getWorld().getBlockState(companion.getBlockPos().up()).toString().contains("snow")
                && !this.firstSnowDetected) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("event:first_snow");
                companion.getMemorySystem().record(MemoryEventType.OBSERVATION,
                    "First snowfall observed", 3, companion.getWorld().getTime(), companion.getBlockPos());
                this.firstSnowDetected = true;
                this.cooldown = COOLDOWN;
                return;
            }

            int moonPhase = companion.getWorld().getMoonPhase();
            if (moonPhase == 0 && timeOfDay >= MOONRISE_TIME && timeOfDay < MOONRISE_TIME + 300
                && !this.fullMoonAnnounced) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("event:full_moon_rise");
                this.fullMoonAnnounced = true;
                this.cooldown = COOLDOWN;
            } else if (moonPhase != 0) {
                this.fullMoonAnnounced = false;
            }
            this.lastMoonPhase = moonPhase;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[NaturalEventDetector] Swallowed exception", e); // Silently recover
        }
    }
}
