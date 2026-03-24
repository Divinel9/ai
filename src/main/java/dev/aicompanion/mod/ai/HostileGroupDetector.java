package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class HostileGroupDetector {
    private static final int COOLDOWN_TICKS = 100;
    private static final int GROUP_THRESHOLD = 3;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap == null) return;
        int hostiles = snap.nearbyHostileCount();
        if (hostiles >= GROUP_THRESHOLD) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "alert:hostile_group:count=" + hostiles);
            this.cooldown = COOLDOWN_TICKS;
        }
    }
}
