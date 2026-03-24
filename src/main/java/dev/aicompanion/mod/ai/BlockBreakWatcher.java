package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class BlockBreakWatcher {
    private static final int COOLDOWN_TICKS = 100;
    private int cooldown;
    private int lastHazardCount;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap == null) return;
        int hazards = snap.nearbyHazardBlocks();
        if (hazards > this.lastHazardCount + 2) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "observation:block_break_nearby");
            this.cooldown = COOLDOWN_TICKS;
        }
        this.lastHazardCount = hazards;
    }
}
