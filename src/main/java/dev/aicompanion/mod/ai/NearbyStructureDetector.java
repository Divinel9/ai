package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class NearbyStructureDetector {
    private static final int COOLDOWN_TICKS = 800;
    private static final int VILLAGE_VILLAGER_THRESHOLD = 3;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap == null) return;
        if (snap.nearbyVillagerCount() >= VILLAGE_VILLAGER_THRESHOLD) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "discovery:structure:village");
            this.cooldown = COOLDOWN_TICKS;
        }
    }
}
