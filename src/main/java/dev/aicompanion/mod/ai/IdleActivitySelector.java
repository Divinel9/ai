package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

public final class IdleActivitySelector {
    private static final int COOLDOWN_TICKS = 600;
    private static final String[] ACTIVITIES = {"explore", "gather", "observe"};
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        CompanionPerceptionSnapshot snap = companion.getPerceptionSnapshot();
        if (snap == null) return;
        if (snap.nearbyHostileCount() == 0 && !snap.isCompanionLowHealth()) {
            String activity = ACTIVITIES[companion.getRandom().nextInt(ACTIVITIES.length)];
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "idle:activity:" + activity);
            this.cooldown = COOLDOWN_TICKS;
        }
    }
}
