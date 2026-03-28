package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * React to thunderstorms: urgent shelter, avoid high ground, express fear, track lightning.
 */
public final class ThunderstormResponseController {
    private static final int SHELTER_CHECK_INTERVAL = 40;
    private static final int HIGH_GROUND_THRESHOLD = 100;
    private static final int FEAR_COOLDOWN = 600;

    private int shelterCooldown;
    private int fearCooldown;
    private boolean wasThundering;
    private int lightningStrikesNearby;

    public void tick(CompanionEntity companion) {
        try {
            boolean thundering = companion.getWorld().isThundering();

            if (thundering && !this.wasThundering) {
                companion.getBehaviorSettings().setLastWorkCycleSummary("weather:thunderstorm_started");
                companion.getMemorySystem().record(MemoryEventType.HAZARD,
                    "Thunderstorm began", 4, companion.getWorld().getTime(), companion.getBlockPos());
            } else if (!thundering && this.wasThundering) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "weather:thunderstorm_ended:lightning_count=" + this.lightningStrikesNearby);
                this.lightningStrikesNearby = 0;
            }
            this.wasThundering = thundering;

            if (!thundering) return;

            if (this.shelterCooldown > 0) {
                this.shelterCooldown--;
            } else {
                boolean exposed = companion.getWorld().isSkyVisible(companion.getBlockPos());
                if (exposed) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("action:urgent_shelter:thunderstorm");
                    this.shelterCooldown = SHELTER_CHECK_INTERVAL;
                }
            }

            if (companion.getBlockY() > HIGH_GROUND_THRESHOLD
                && companion.getWorld().isSkyVisible(companion.getBlockPos())) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "alert:high_ground_lightning:y=" + companion.getBlockY());
            }

            if (this.fearCooldown > 0) {
                this.fearCooldown--;
            } else {
                companion.getBehaviorSettings().setLastWorkCycleSummary("emotion:fear:thunderstorm");
                this.fearCooldown = FEAR_COOLDOWN;
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[ThunderstormResponseController] Swallowed exception", e); // Silently recover
        }
    }

    public void onLightningStrikeNearby() {
        this.lightningStrikesNearby++;
    }

    public int getLightningStrikesNearby() {
        return this.lightningStrikesNearby;
    }
}
