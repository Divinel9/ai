package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class RainShelterSeeker {
    private static final int COOLDOWN_TICKS = 400;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap == null) return;
        if ("rain".equalsIgnoreCase(snap.weather()) || snap.isStormy()) {
            boolean exposed = companion.getWorld().isSkyVisible(companion.getBlockPos());
            if (exposed) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "action:seek_shelter:rain");
                this.cooldown = COOLDOWN_TICKS;
            }
        }
    }
}
