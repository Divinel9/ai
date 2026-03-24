package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class FoodLevelWatcher {
    private static final int COOLDOWN_TICKS = 200;
    private static final int HUNGRY_THRESHOLD = 8;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap == null) return;
        int food = snap.companionFoodLevel();
        if (food <= HUNGRY_THRESHOLD) {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "status:hungry:food=" + food);
            this.cooldown = COOLDOWN_TICKS;
        }
    }
}
