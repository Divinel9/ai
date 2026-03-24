package dev.aicompanion.mod.ai;
import dev.aicompanion.mod.entity.CompanionEntity;
public final class HungerReactionController {
    private static final int CHECK_INTERVAL = 200;
    private static final int HUNGRY_THRESHOLD = 6;
    private int cooldown;
    private boolean warned;
    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        this.cooldown = CHECK_INTERVAL;
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap != null && snap.companionFoodLevel() <= HUNGRY_THRESHOLD && !this.warned) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("status:companion_hungry:food=" + snap.companionFoodLevel());
            this.warned = true;
        } else if (snap != null && snap.companionFoodLevel() > HUNGRY_THRESHOLD + 4) {
            this.warned = false;
        }
    }
}
