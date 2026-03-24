package dev.aicompanion.mod.relationship;

public final class RelationshipNotificationEmitter {
    static final String NOTIFY_MILESTONE = "notify.milestone";
    static final String NOTIFY_DECAY = "notify.decay";
    static final String NOTIFY_BETRAYAL = "notify.betrayal";
    static final long NOTIFICATION_COOLDOWN_TICKS = 1200L;

    public String emitNotification(String eventType, double trustLevel) {
        String prefix = switch (eventType == null ? "" : eventType) {
            case "milestone" -> NOTIFY_MILESTONE;
            case "decay" -> NOTIFY_DECAY;
            case "betrayal" -> NOTIFY_BETRAYAL;
            default -> "notify.relationship";
        };
        return prefix + ":trust=" + Math.round(trustLevel);
    }

    public boolean isDuplicateNotification(String eventType, long lastNotifyTick, long currentTick) {
        return eventType != null && currentTick - lastNotifyTick < NOTIFICATION_COOLDOWN_TICKS;
    }
}
