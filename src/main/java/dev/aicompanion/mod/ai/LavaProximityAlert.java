package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class LavaProximityAlert {
    private static final int COOLDOWN_TICKS = 80;
    private static final double ALERT_DISTANCE = 5.0;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap == null) return;
        if (snap.nearestHazardPos().isPresent()) {
            double dist = Math.sqrt(companion.getBlockPos().getSquaredDistance(snap.nearestHazardPos().get()));
            if (dist <= ALERT_DISTANCE) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "alert:lava:distance=" + (int) dist);
                this.cooldown = COOLDOWN_TICKS;
            }
        }
    }
}
