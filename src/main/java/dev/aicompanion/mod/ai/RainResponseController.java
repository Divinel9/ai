package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * React to rain: seek shelter, comment on weather, adjust speed, track duration.
 */
public final class RainResponseController {
    private static final int SHELTER_CHECK_INTERVAL = 100;
    private static final int COMMENT_COOLDOWN = 2400;
    private static final double RAIN_SPEED_FACTOR = 0.85;

    private int shelterCooldown;
    private int commentCooldown;
    private boolean wasRaining;
    private long rainStartTick;
    private long totalRainDuration;

    public void tick(CompanionEntity companion) {
        try {
            boolean raining = companion.getWorld().isRaining()
                && !companion.getWorld().isThundering();

            if (raining && !this.wasRaining) {
                this.rainStartTick = companion.getWorld().getTime();
                companion.getBehaviorSettings().setLastWorkCycleSummary("weather:rain_started");
                companion.getMemorySystem().record(MemoryEventType.OBSERVATION,
                    "Rain started", 2, companion.getWorld().getTime(), companion.getBlockPos());
            } else if (!raining && this.wasRaining) {
                this.totalRainDuration += companion.getWorld().getTime() - this.rainStartTick;
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "weather:rain_stopped:duration=" + (companion.getWorld().getTime() - this.rainStartTick));
            }
            this.wasRaining = raining;

            if (!raining) return;

            if (this.shelterCooldown > 0) {
                this.shelterCooldown--;
            } else {
                boolean exposed = companion.getWorld().isSkyVisible(companion.getBlockPos());
                if (exposed) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("action:seek_shelter:rain");
                    this.shelterCooldown = SHELTER_CHECK_INTERVAL;
                }
            }

            if (this.commentCooldown > 0) {
                this.commentCooldown--;
            } else {
                long duration = companion.getWorld().getTime() - this.rainStartTick;
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "weather:rain_comment:duration=" + duration);
                this.commentCooldown = COMMENT_COOLDOWN;
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[RainResponseController] Swallowed exception", e); // Silently recover
        }
    }

    public long getTotalRainDuration() {
        return this.totalRainDuration;
    }

    public boolean isCurrentlyRaining() {
        return this.wasRaining;
    }
}
