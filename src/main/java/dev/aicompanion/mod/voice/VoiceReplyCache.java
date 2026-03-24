package dev.aicompanion.mod.voice;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class VoiceReplyCache {
    private static final int DEFAULT_DISTANCE_THRESHOLD = 2;

    private final int maxEntriesPerPlayer;
    private final long ttlMs;
    private final ConcurrentMap<UUID, Deque<Entry>> entriesByPlayer = new ConcurrentHashMap<>();

    public VoiceReplyCache(int maxEntriesPerPlayer, long ttlMs) {
        this.maxEntriesPerPlayer = Math.max(1, maxEntriesPerPlayer);
        this.ttlMs = Math.max(1L, ttlMs);
    }

    public boolean shouldSuppress(UUID playerUuid, String text, long nowMs) {
        if (playerUuid == null || text == null || text.isBlank()) {
            return false;
        }
        Deque<Entry> entries = this.entriesByPlayer.get(playerUuid);
        if (entries == null) {
            return false;
        }
        pruneExpired(entries, nowMs);
        for (Entry entry : entries) {
            if (matches(entry.text(), text)) {
                return true;
            }
        }
        return false;
    }

    public void record(UUID playerUuid, String text, long nowMs) {
        if (playerUuid == null || text == null || text.isBlank()) {
            return;
        }
        Deque<Entry> entries = this.entriesByPlayer.computeIfAbsent(playerUuid, ignored -> new ArrayDeque<>());
        pruneExpired(entries, nowMs);
        entries.addFirst(new Entry(text, nowMs));
        while (entries.size() > this.maxEntriesPerPlayer) {
            entries.removeLast();
        }
    }

    public static int levenshteinDistance(String a, String b) {
        String left = a == null ? "" : a;
        String right = b == null ? "" : b;
        int[] prev = new int[right.length() + 1];
        int[] curr = new int[right.length() + 1];
        for (int j = 0; j <= right.length(); j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= left.length(); i++) {
            curr[0] = i;
            for (int j = 1; j <= right.length(); j++) {
                int cost = left.charAt(i - 1) == right.charAt(j - 1) ? 0 : 1;
                curr[j] = Math.min(Math.min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] swap = prev;
            prev = curr;
            curr = swap;
        }
        return prev[right.length()];
    }

    private boolean matches(String previous, String next) {
        return previous.equals(next) || levenshteinDistance(previous, next) <= DEFAULT_DISTANCE_THRESHOLD;
    }

    private void pruneExpired(Deque<Entry> entries, long nowMs) {
        Iterator<Entry> iterator = entries.descendingIterator();
        while (iterator.hasNext()) {
            Entry entry = iterator.next();
            if (nowMs >= entry.recordedAtMs() && nowMs - entry.recordedAtMs() > this.ttlMs) {
                iterator.remove();
            }
        }
    }

    private record Entry(String text, long recordedAtMs) {
    }
}
