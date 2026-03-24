package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rate limits expensive companion operations.
 * Enforces max blocks broken per tick, items used per minute,
 * and API calls per hour.
 */
public final class SafetyRateLimiter {

    private static final int MAX_BLOCKS_PER_TICK = 3;
    private static final int MAX_ITEMS_PER_MINUTE = 30;
    private static final int MAX_API_CALLS_PER_HOUR = 120;

    private final Map<String, RateWindow> windows = new ConcurrentHashMap<>();
    private int totalThrottled;

    /**
     * Check if a block break is allowed this tick.
     *
     * @return 0 if allowed, 1 if rate limited
     */
    public int checkBlockBreak(long currentTick) {
        return checkRate("blocks_tick_" + currentTick, MAX_BLOCKS_PER_TICK);
    }

    /**
     * Check if an item use is allowed this minute.
     *
     * @return 0 if allowed, 1 if rate limited
     */
    public int checkItemUse(long currentTimeMs) {
        long minuteKey = currentTimeMs / 60_000L;
        return checkRate("items_min_" + minuteKey, MAX_ITEMS_PER_MINUTE);
    }

    /**
     * Check if an API call is allowed this hour.
     *
     * @return 0 if allowed, 1 if rate limited
     */
    public int checkApiCall(long currentTimeMs) {
        long hourKey = currentTimeMs / 3_600_000L;
        return checkRate("api_hour_" + hourKey, MAX_API_CALLS_PER_HOUR);
    }

    /**
     * Generic rate check. Increments the counter and checks against the limit.
     *
     * @return 0 if allowed, 1 if rate limited
     */
    public int checkRate(String key, int maxCount) {
        if (key == null) {
            return 0;
        }
        try {
            RateWindow window = this.windows.computeIfAbsent(key, k -> new RateWindow());
            if (window.count >= maxCount) {
                this.totalThrottled++;
                AiCompanionMod.LOGGER.debug("SafetyRateLimiter: throttled '{}' (count={}, max={})",
                    key, window.count, maxCount);
                return 1;
            }
            window.count++;
            return 0;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("SafetyRateLimiter: rate check failed for '{}'", key, e);
            return 0;
        }
    }

    /**
     * Get the remaining quota for a rate key.
     */
    public int remaining(String key, int maxCount) {
        if (key == null) {
            return maxCount;
        }
        RateWindow window = this.windows.get(key);
        if (window == null) {
            return maxCount;
        }
        return Math.max(0, maxCount - window.count);
    }

    /**
     * Clean up old rate windows to prevent memory leak.
     * Should be called periodically.
     */
    public void cleanup(int maxEntries) {
        if (this.windows.size() > maxEntries) {
            int toRemove = this.windows.size() - maxEntries;
            var iterator = this.windows.entrySet().iterator();
            while (iterator.hasNext() && toRemove > 0) {
                iterator.next();
                iterator.remove();
                toRemove--;
            }
        }
    }

    /**
     * Reset all rate limits.
     */
    public void reset() {
        this.windows.clear();
    }

    public int totalThrottled() {
        return this.totalThrottled;
    }

    public int activeWindows() {
        return this.windows.size();
    }

    private static final class RateWindow {
        int count;
    }
}
