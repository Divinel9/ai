package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class WorkEfficiencyTracker {
    private static final int REPORT_INTERVAL_TICKS = 1200;
    private int tickCounter;
    private int lastItemCount;

    public void tick(CompanionEntity companion) {
        this.tickCounter++;
        if (this.tickCounter < REPORT_INTERVAL_TICKS) return;
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap == null) return;
        int items = snap.nearbyDroppedItemCount();
        int collected = Math.max(0, this.lastItemCount - items);
        companion.getBehaviorSettings().setLastWorkCycleSummary(
            "status:work_efficiency:collected=" + collected);
        this.lastItemCount = items;
        this.tickCounter = 0;
    }
}
