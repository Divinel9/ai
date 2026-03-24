package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class VillagerTradeScanner {
    private static final int COOLDOWN_TICKS = 600;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap == null) return;
        if (snap.nearbyVillagerCount() > 0) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "discovery:villager_trade:villagers=" + snap.nearbyVillagerCount());
            this.cooldown = COOLDOWN_TICKS;
        }
    }
}
