package dev.aicompanion.mod.task;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public final class ExcitedCircleBehavior {
    static final double CIRCLE_RADIUS = 3.0D;
    static final double CIRCLE_SPEED = 0.15D;
    static final int MAX_CIRCLES = 3;
    private static final int WAYPOINT_INTERVAL_TICKS = 5;
    private static final double ORBIT_SPEED = 1.1D;

    private boolean active;
    private double orbitAngle;
    private double travelledAngle;
    private long lastWaypointTick = -WAYPOINT_INTERVAL_TICKS;
    private String lastStatusCode = "";

    public void tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) {
            clear();
            return;
        }
        if (!this.active && shouldActivate(companion)) {
            start(companion, owner);
        }
        if (!this.active) {
            return;
        }
        if (companion.getEmotionController().getCurrent() != EmotionState.EXCITED || companion.getPerceptionSnapshot().nearbyHostileCount() > 0) {
            clear();
            return;
        }
        circleAround(companion, owner);
    }

    public String lastStatusCode() {
        return this.lastStatusCode;
    }

    void calculateCirclePath(CompanionEntity companion, ServerPlayerEntity owner) {
        long currentTick = companion.getWorld().getTime();
        if (currentTick - this.lastWaypointTick < WAYPOINT_INTERVAL_TICKS) {
            return;
        }
        this.lastWaypointTick = currentTick;
        double targetX = owner.getX() + Math.cos(this.orbitAngle) * CIRCLE_RADIUS;
        double targetZ = owner.getZ() + Math.sin(this.orbitAngle) * CIRCLE_RADIUS;
        companion.getNavigation().startMovingTo(targetX, owner.getY(), targetZ, ORBIT_SPEED);
    }

    private void circleAround(CompanionEntity companion, ServerPlayerEntity owner) {
        this.orbitAngle += CIRCLE_SPEED;
        this.travelledAngle += CIRCLE_SPEED;
        this.lastStatusCode = "task:excited_circle:circles=" + completedCircles() + ":max=" + MAX_CIRCLES;
        companion.getBehaviorSettings().setLastWorkCycleSummary(this.lastStatusCode);
        companion.getBehaviorSettings().setLastDialogueContextSummary(this.lastStatusCode);
        companion.getLookControl().lookAt(owner, (float) 20.0D, (float) 20.0D);
        calculateCirclePath(companion, owner);
        if (completedCircles() >= MAX_CIRCLES) {
            clear();
        }
    }

    private boolean shouldActivate(CompanionEntity companion) {
        return companion.getEmotionController().getCurrent() == EmotionState.EXCITED
            && companion.getPerceptionSnapshot().ownerVisible()
            && !companion.getSitController().isSitting();
    }

    private void start(CompanionEntity companion, ServerPlayerEntity owner) {
        this.active = true;
        this.orbitAngle = Math.atan2(companion.getZ() - owner.getZ(), companion.getX() - owner.getX());
        this.travelledAngle = 0.0D;
        this.lastWaypointTick = -WAYPOINT_INTERVAL_TICKS;
        String summary = companion.getBehaviorSettings().getLastWorkCycleSummary();
        if (summary.contains("diamond")) {
            companion.getBehaviorSettings().setLastDialogueReply(ResponseTemplateLoader.get("excited_diamond", "dialogue:excited:diamond"));
        } else if (summary.startsWith("goal:") || summary.startsWith("routine:goal:")) {
            companion.getBehaviorSettings().setLastDialogueReply(ResponseTemplateLoader.get("excited_goal", "dialogue:excited:goal"));
        } else {
            companion.getBehaviorSettings().setLastDialogueReply(ResponseTemplateLoader.get("excited_circle", "dialogue:excited:circle"));
        }
    }

    private int completedCircles() {
        return (int) Math.floor(this.travelledAngle / (Math.PI * 2.0D));
    }

    private void clear() {
        this.active = false;
        this.travelledAngle = 0.0D;
    }
}
