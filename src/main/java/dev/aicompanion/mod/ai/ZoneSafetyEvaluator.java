package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class ZoneSafetyEvaluator {
    private static final int COOLDOWN_TICKS = 300;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap == null) return;
        int safety = 100;
        safety -= snap.nearbyHostileCount() * 15;
        safety -= snap.nearbyHazardBlocks() * 5;
        if (snap.isNight()) safety -= 10;
        if (snap.isStormy()) safety -= 5;
        if (snap.isCompanionLowHealth()) safety -= 10;
        safety = Math.max(0, Math.min(100, safety));
        companion.getBehaviorSettings().setLastWorkCycleSummary(
            "status:zone_safety:" + safety);
        this.cooldown = COOLDOWN_TICKS;
    }
}
