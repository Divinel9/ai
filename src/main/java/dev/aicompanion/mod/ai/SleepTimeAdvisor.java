package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class SleepTimeAdvisor {
    private static final int COOLDOWN_TICKS = 600;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap == null) return;
        if (snap.isNight() && snap.nearbyHostileCount() == 0 && !snap.isCompanionLowHealth()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "suggest:sleep");
            this.cooldown = COOLDOWN_TICKS;
        }
    }
}
