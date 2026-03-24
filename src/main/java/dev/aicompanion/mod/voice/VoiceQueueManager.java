package dev.aicompanion.mod.voice;

import java.util.ArrayDeque;
import java.util.Deque;

public final class VoiceQueueManager {
    static final int MAX_VOICE_QUEUE_SIZE = 3;
    static final int PRIORITY_COMBAT = 4;
    static final int PRIORITY_ALERT = 3;
    static final int PRIORITY_NORMAL = 2;
    static final int PRIORITY_MUMBLE = 1;
    static final long SPEECH_LOCK_TIMEOUT_TICKS = 200L;

    private final Deque<VoiceReplyRequest> queue = new ArrayDeque<>();
    private boolean speechLocked;
    private long speechLockTick = Long.MIN_VALUE;
    private long syntheticTick;

    public void enqueue(VoiceReplyRequest request) {
        if (request == null) {
            return;
        }
        this.queue.addLast(request);
        while (this.queue.size() > MAX_VOICE_QUEUE_SIZE) {
            this.queue.removeFirst();
        }
    }

    public int size() {
        return this.queue.size();
    }

    public void clear() {
        this.queue.clear();
    }

    public boolean acquireSpeechLock() {
        this.syntheticTick++;
        return acquireSpeechLock(this.syntheticTick);
    }

    public boolean acquireSpeechLock(long currentTick) {
        if (this.speechLocked && currentTick - this.speechLockTick <= SPEECH_LOCK_TIMEOUT_TICKS) {
            return false;
        }
        this.speechLocked = true;
        this.speechLockTick = currentTick;
        return true;
    }

    public void releaseSpeechLock() {
        this.speechLocked = false;
        this.speechLockTick = Long.MIN_VALUE;
    }

    public boolean isSpeechLocked(long currentTick) {
        return this.speechLocked && currentTick - this.speechLockTick <= SPEECH_LOCK_TIMEOUT_TICKS;
    }

    public int getPriority(VoiceCategory category) {
        return switch (category == null ? VoiceCategory.NORMAL : category) {
            case COMBAT -> PRIORITY_COMBAT;
            case ALERT -> PRIORITY_ALERT;
            case NORMAL -> PRIORITY_NORMAL;
            case MUMBLE -> PRIORITY_MUMBLE;
        };
    }

    public enum VoiceCategory {
        COMBAT,
        ALERT,
        NORMAL,
        MUMBLE
    }
}
