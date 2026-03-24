package dev.aicompanion.mod.voice;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class VoiceSessionTracker {
    private static final long SESSION_TIMEOUT_MS = 60_000L;
    static final int MAX_VOICE_LOG_ENTRIES = 100;

    private final ConcurrentMap<UUID, SessionState> sessions = new ConcurrentHashMap<>();
    private final List<VoiceInteractionLog> voiceLogs = new ArrayList<>();
    private VoiceActivityStatus voiceActivityStatus = VoiceActivityStatus.IDLE;

    public void recordUtterance(UUID playerUuid, long nowMs) {
        if (playerUuid == null) return;
        SessionState current = this.sessions.get(playerUuid);
        if (current == null || nowMs - current.lastUtteranceMs() > SESSION_TIMEOUT_MS) {
            this.sessions.put(playerUuid, new SessionState(1, nowMs));
        } else {
            this.sessions.put(playerUuid, new SessionState(current.utteranceCount() + 1, nowMs));
        }
    }

    public int getUtteranceCount(UUID playerUuid) {
        SessionState state = playerUuid == null ? null : this.sessions.get(playerUuid);
        return state == null ? 0 : state.utteranceCount();
    }

    public long getLastUtteranceMs(UUID playerUuid) {
        SessionState state = playerUuid == null ? null : this.sessions.get(playerUuid);
        return state == null ? -1L : state.lastUtteranceMs();
    }

    public boolean isSessionActive(UUID playerUuid, long nowMs) {
        SessionState state = playerUuid == null ? null : this.sessions.get(playerUuid);
        return state != null && nowMs - state.lastUtteranceMs() <= SESSION_TIMEOUT_MS;
    }

    public VoiceActivityStatus getVoiceActivityStatus() {
        return this.voiceActivityStatus;
    }

    public boolean transitionStatus(VoiceActivityStatus newStatus) {
        VoiceActivityStatus resolved = newStatus == null ? VoiceActivityStatus.IDLE : newStatus;
        if (!isValidTransition(this.voiceActivityStatus, resolved)) {
            return false;
        }
        this.voiceActivityStatus = resolved;
        return true;
    }

    public void logVoiceInteraction(String playerSaid, String companionSaid, long tick) {
        this.voiceLogs.add(new VoiceInteractionLog(playerSaid == null ? "" : playerSaid, companionSaid == null ? "" : companionSaid, tick));
        while (this.voiceLogs.size() > MAX_VOICE_LOG_ENTRIES) {
            this.voiceLogs.remove(0);
        }
    }

    public List<VoiceInteractionLog> getVoiceLogs() {
        return List.copyOf(this.voiceLogs);
    }

    private boolean isValidTransition(VoiceActivityStatus from, VoiceActivityStatus to) {
        if (from == to) {
            return true;
        }
        return switch (from) {
            case IDLE -> to == VoiceActivityStatus.LISTENING || to == VoiceActivityStatus.PROCESSING;
            case LISTENING -> to == VoiceActivityStatus.PROCESSING || to == VoiceActivityStatus.IDLE;
            case PROCESSING -> to == VoiceActivityStatus.SPEAKING || to == VoiceActivityStatus.IDLE;
            case SPEAKING -> to == VoiceActivityStatus.IDLE || to == VoiceActivityStatus.LISTENING;
        };
    }

    private record SessionState(int utteranceCount, long lastUtteranceMs) {
    }

    public record VoiceInteractionLog(String playerSaid, String companionSaid, long tick) {
    }

    public enum VoiceActivityStatus {
        IDLE,
        LISTENING,
        SPEAKING,
        PROCESSING
    }
}
