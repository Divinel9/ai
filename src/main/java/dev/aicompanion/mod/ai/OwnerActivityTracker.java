package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class OwnerActivityTracker {
    private static final int COOLDOWN_TICKS = 200;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap == null || snap.playerState().isEmpty()) return;
        PlayerStateSnapshot ps = snap.playerState().get();
        String activity = ps.sprinting() ? "combat"
            : ps.sneaking() ? "mining"
            : "idle";
        companion.getBehaviorSettings().setLastWorkCycleSummary(
            "player:activity:" + activity);
        this.cooldown = COOLDOWN_TICKS;
    }
}
