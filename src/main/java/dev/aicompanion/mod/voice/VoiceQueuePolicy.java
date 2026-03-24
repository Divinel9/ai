package dev.aicompanion.mod.voice;

public enum VoiceQueuePolicy {
    OVERRIDE,
    QUEUE,
    DISCARD;

    static final long QUEUE_DROP_AGE_TICKS = 60L;
    static final int PREEMPTIVE_PRIORITY_FLOOR = VoiceQueueManager.PRIORITY_ALERT;

    public static boolean shouldDropQueuedVoice(int queueSize, long queuedTick, long currentTick) {
        return queueSize >= VoicePriorityQueue.VOICE_QUEUE_MAX || (queuedTick > 0L && currentTick - queuedTick >= QUEUE_DROP_AGE_TICKS);
    }

    public static VoiceQueuePolicy resolveWhilePlaying(int currentPriority, int incomingPriority) {
        if (incomingPriority > currentPriority) {
            return OVERRIDE;
        }
        if (incomingPriority == currentPriority && incomingPriority >= PREEMPTIVE_PRIORITY_FLOOR) {
            return OVERRIDE;
        }
        return DISCARD;
    }

    public boolean replacesCurrent() {
        return this == OVERRIDE;
    }
}
