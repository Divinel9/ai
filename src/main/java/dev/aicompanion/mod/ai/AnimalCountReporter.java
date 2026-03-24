package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class AnimalCountReporter {
    private static final int COOLDOWN_TICKS = 300;
    private int cooldown;
    private int lastPassiveCount;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap == null) return;
        int current = snap.nearbyPassiveCount();
        if (current != this.lastPassiveCount && current > 0) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "observation:animals:count=" + current);
            this.lastPassiveCount = current;
            this.cooldown = COOLDOWN_TICKS;
        }
    }
}
