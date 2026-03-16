package dev.aicompanion.mod.voice;

import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class VoiceTranscriptDeduplicator {
    private static final long DUPLICATE_TRANSCRIPT_COOLDOWN_MS = 2000L;

    private final ConcurrentMap<UUID, RecentTranscript> recentByPlayer = new ConcurrentHashMap<>();

    public boolean shouldSuppress(UUID playerUuid, SpeechInput input, long now) {
        if (playerUuid == null || input == null) {
            return false;
        }
        String normalized = normalizeTranscript(input.transcript());
        if (normalized.isBlank()) {
            return false;
        }

        RecentTranscript previous = this.recentByPlayer.get(playerUuid);
        if (previous != null
            && previous.normalizedTranscript().equals(normalized)
            && now >= previous.recordedAtMillis()
            && now - previous.recordedAtMillis() <= DUPLICATE_TRANSCRIPT_COOLDOWN_MS) {
            return true;
        }

        this.recentByPlayer.put(playerUuid, new RecentTranscript(normalized, now));
        return false;
    }

    static String normalizeTranscript(String transcript) {
        if (transcript == null) {
            return "";
        }
        String normalized = transcript.trim()
            .replaceAll("\\s+", " ")
            .replaceAll("[.!?]+$", "")
            .replaceAll("[\\u3002\\uff01\\uff1f]+$", "")
            .trim()
            .toLowerCase(Locale.ROOT);
        return normalized;
    }

    public void resetForTest() {
        this.recentByPlayer.clear();
    }

    private record RecentTranscript(String normalizedTranscript, long recordedAtMillis) {
    }
}