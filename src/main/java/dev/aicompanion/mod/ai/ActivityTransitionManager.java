package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

/**
 * Smooth transitions between activities.
 * Fade out current, fade in next. Status announcements.
 */
public final class ActivityTransitionManager {

    private static final int TRANSITION_TICKS = 40;
    private static final int COOLDOWN_TICKS = 20;

    private String currentActivity = "idle";
    private String pendingActivity = "";
    private int transitionProgress;
    private boolean transitioning;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) {
                this.cooldown--;
                return;
            }

            if (!this.transitioning) {
                return;
            }

            this.transitionProgress++;

            if (this.transitionProgress >= TRANSITION_TICKS) {
                completeTransition(companion);
            } else if (this.transitionProgress == TRANSITION_TICKS / 2) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "transition:switching:" + this.currentActivity + "->" + this.pendingActivity);
            }
        } catch (Exception e) {
            this.transitioning = false;
            this.transitionProgress = 0;
        }
    }

    public String requestTransition(CompanionEntity companion, String newActivity) {
        try {
            if (newActivity.equals(this.currentActivity)) {
                return "transition:same_activity";
            }

            if (this.transitioning) {
                return "transition:already_transitioning";
            }

            if (this.cooldown > 0) {
                return "transition:cooldown";
            }

            this.pendingActivity = newActivity;
            this.transitioning = true;
            this.transitionProgress = 0;

            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "transition:start:" + this.currentActivity + "->" + newActivity);
            return "transition:started";
        } catch (Exception e) {
            return "transition:error";
        }
    }

    private void completeTransition(CompanionEntity companion) {
        String previous = this.currentActivity;
        this.currentActivity = this.pendingActivity;
        this.pendingActivity = "";
        this.transitioning = false;
        this.transitionProgress = 0;
        this.cooldown = COOLDOWN_TICKS;

        companion.getBehaviorSettings().setLastWorkCycleSummary(
            "transition:complete:" + previous + "->" + this.currentActivity);
    }

    public void forceTransition(String newActivity) {
        this.currentActivity = newActivity;
        this.pendingActivity = "";
        this.transitioning = false;
        this.transitionProgress = 0;
        this.cooldown = 0;
    }

    public String getCurrentActivity() {
        return this.currentActivity;
    }

    public boolean isTransitioning() {
        return this.transitioning;
    }

    public float getTransitionProgress() {
        if (!this.transitioning) return 0.0F;
        return (float) this.transitionProgress / TRANSITION_TICKS;
    }

    public String getPendingActivity() {
        return this.pendingActivity;
    }
}
