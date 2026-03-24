package dev.aicompanion.mod.ai;
import dev.aicompanion.mod.entity.CompanionEntity;
public final class MilkBucketReminder {
    private static final int INTERVAL = 1200;
    private int cooldown;
    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        this.cooldown = INTERVAL;
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap != null && snap.nearbyPassiveCount() > 0 && companion.getHealth() < companion.getMaxHealth()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("suggest:milk_for_healing");
        }
    }
}
