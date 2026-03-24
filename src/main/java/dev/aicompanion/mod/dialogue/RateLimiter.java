package dev.aicompanion.mod.dialogue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-player rate limiting for dialogue messages.
 * Tracks message timestamps and rejects if the player exceeds the configured limit.
 */
public final class RateLimiter {

    private static final int MAX_MESSAGES = 10;
    private static final long WINDOW_MS = 30_000L;

    private static final ConcurrentHashMap<UUID, Deque<Long>> PLAYER_TIMESTAMPS = new ConcurrentHashMap<>();

    private RateLimiter() {
    }

    /**
     * Checks whether the player has exceeded the rate limit.
     *
     * @param playerId the UUID of the player
     * @return an optional rejection reason if rate limited, empty otherwise
     */
    public static Optional<String> check(UUID playerId) {
        if (playerId == null) {
            return Optional.empty();
        }
        long now = System.currentTimeMillis();
        Deque<Long> timestamps = PLAYER_TIMESTAMPS.computeIfAbsent(playerId, k -> new ArrayDeque<>());

        synchronized (timestamps) {
            // Evict timestamps outside the window
            while (!timestamps.isEmpty() && now - timestamps.peekFirst() > WINDOW_MS) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= MAX_MESSAGES) {
                return Optional.of("rate_limited");
            }
            timestamps.addLast(now);
        }
        return Optional.empty();
    }

    /**
     * Resets rate limit state for a player (e.g., on disconnect).
     */
    public static void reset(UUID playerId) {
        if (playerId != null) {
            PLAYER_TIMESTAMPS.remove(playerId);
        }
    }

    /**
     * Clears all rate limit state.
     */
    public static void resetAll() {
        PLAYER_TIMESTAMPS.clear();
    }
}
