package dev.aicompanion.mod.ai;
import dev.aicompanion.mod.entity.CompanionEntity;
public final class DropItemReminderController {
    private static final int CHECK_INTERVAL = 600;
    private int cooldown;
    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        this.cooldown = CHECK_INTERVAL;
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap != null && snap.nearbyDroppedItemCount() > 0) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("remind:items_on_ground:count=" + snap.nearbyDroppedItemCount());
        }
    }
}
