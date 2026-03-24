package dev.aicompanion.mod.ai;
import dev.aicompanion.mod.entity.CompanionEntity;
public final class ChestLootReporter {
    private static final int INTERVAL = 600;
    private int cooldown;
    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        this.cooldown = INTERVAL;
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap != null && snap.nearbyContainerBlocks() > 0) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("observation:containers_nearby:count=" + snap.nearbyContainerBlocks());
        }
    }
}
