package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class ContainerFullMonitor {
    private static final int COOLDOWN_TICKS = 600;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap == null) return;
        if (snap.nearbyContainerBlocks() > 0 && snap.nearestContainerPos().isPresent()) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "observation:container_full");
            this.cooldown = COOLDOWN_TICKS;
        }
    }
}
