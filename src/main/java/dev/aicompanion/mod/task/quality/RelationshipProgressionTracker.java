package dev.aicompanion.mod.task.quality;

public final class RelationshipProgressionTracker {
    public static final long RELATIONSHIP_TRACK_INTERVAL = 12000L;

    public float trackProgression(float currentTrust, float previousTrust, long intervalTicks) {
        float delta = Math.max(0.0f, currentTrust - previousTrust);
        long safeInterval = Math.max(1L, intervalTicks);
        return delta * (RELATIONSHIP_TRACK_INTERVAL / (float) safeInterval);
    }
}
