package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class ItemDropProximityAlert {
    private static final int COOLDOWN_TICKS = 200;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap == null) return;
        if (snap.nearbyDroppedItemCount() > 0 && snap.nearestDroppedItemPos().isPresent()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "discovery:item_drop:count=" + snap.nearbyDroppedItemCount());
            this.cooldown = COOLDOWN_TICKS;
        }
    }
}
