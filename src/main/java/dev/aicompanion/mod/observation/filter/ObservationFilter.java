package dev.aicompanion.mod.observation.filter;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ObservationFilter {
    public static final int DUPLICATE_COOLDOWN_TICKS = 60;
    private static final int CACHE_MAX_SIZE = 200;
    private static final long CLEANUP_INTERVAL_TICKS = 600L;
    private static final long ENTRY_TTL_TICKS = 1200L;
    private static final boolean PRIVACY_FILTER_ENABLED = true;
    private static final int ALLOWED_PUBLIC_DATA_TYPES = 3;
    private static final double MASK_REPLACEMENT_VALUE = 0.0D;
    private final LinkedHashMap<String, Long> lastSeenTick = new LinkedHashMap<>();
    private static final int DEFAULT_PRIORITY_THRESHOLD = 1;
    private int priorityThreshold = DEFAULT_PRIORITY_THRESHOLD;

    public boolean shouldReport(String eventCode, long currentTick) {
        if (eventCode == null || eventCode.isBlank()) {
            return false;
        }
        long lastTick = this.lastSeenTick.getOrDefault(eventCode, Long.MIN_VALUE);
        if (lastTick != Long.MIN_VALUE && currentTick - lastTick < DUPLICATE_COOLDOWN_TICKS) {
            return false;
        }
        recordSeen(eventCode, currentTick);
        return true;
    }

    public boolean shouldReport(String observationType, int priority, long lastReportTick, long currentTick) {
        if (observationType == null || observationType.isBlank() || priority < this.priorityThreshold) {
            return false;
        }
        long cooldown = getCooldown(observationType);
        boolean allowed = lastReportTick < 0L || Math.max(0L, currentTick) - lastReportTick >= cooldown;
        if (allowed) {
            recordSeen(observationType, currentTick);
        }
        return allowed;
    }

    public long getCooldown(String type) {
        String normalized = type == null ? "" : type.toLowerCase(java.util.Locale.ROOT);
        if (normalized.contains("boss") || normalized.contains("critical")) {
            return 0L;
        }
        if (normalized.contains("hazard") || normalized.contains("hostile")) {
            return DUPLICATE_COOLDOWN_TICKS / 2L;
        }
        return DUPLICATE_COOLDOWN_TICKS;
    }

    public void setPriorityThreshold(int threshold) {
        this.priorityThreshold = Math.max(0, threshold);
    }

    public boolean isThrottled(String type, long currentTick) {
        if (type == null || type.isBlank()) {
            return false;
        }
        trimCache(Math.max(0L, currentTick));
        long lastTick = this.lastSeenTick.getOrDefault(type, Long.MIN_VALUE);
        return lastTick != Long.MIN_VALUE && Math.max(0L, currentTick) - lastTick < getCooldown(type);
    }

    public boolean shouldMask(String dataType, boolean ownerApproved) {
        if (!PRIVACY_FILTER_ENABLED) {
            return false;
        }
        if (ownerApproved) {
            return false;
        }
        String normalized = dataType == null ? "" : dataType.trim().toLowerCase(java.util.Locale.ROOT);
        return normalized.contains("inventory") || normalized.contains("history") || normalized.contains("path");
    }

    public Map<String, Double> applyPrivacy(Map<String, Double> observationValues, boolean ownerApproved) {
        if (observationValues == null || observationValues.isEmpty()) {
            return Map.of();
        }
        Map<String, Double> filtered = new HashMap<>();
        int publicCount = 0;
        for (Map.Entry<String, Double> entry : observationValues.entrySet()) {
            if (publicCount >= ALLOWED_PUBLIC_DATA_TYPES && !ownerApproved) {
                filtered.put(entry.getKey(), MASK_REPLACEMENT_VALUE);
                continue;
            }
            if (shouldMask(entry.getKey(), ownerApproved)) {
                filtered.put(entry.getKey(), MASK_REPLACEMENT_VALUE);
                continue;
            }
            filtered.put(entry.getKey(), entry.getValue() == null ? MASK_REPLACEMENT_VALUE : entry.getValue());
            publicCount++;
        }
        return Map.copyOf(filtered);
    }

    public boolean shouldCleanup(long currentTick) {
        return currentTick >= 0L && currentTick % CLEANUP_INTERVAL_TICKS == 0L;
    }

    public int cleanup(long currentTick) {
        int before = this.lastSeenTick.size();
        trimCache(Math.max(0L, currentTick));
        return Math.max(0, before - this.lastSeenTick.size());
    }

    public int cacheSize() {
        return this.lastSeenTick.size();
    }

    private void recordSeen(String key, long currentTick) {
        this.lastSeenTick.remove(key);
        this.lastSeenTick.put(key, Math.max(0L, currentTick));
        trimCache(Math.max(0L, currentTick));
    }

    private void trimCache(long currentTick) {
        Iterator<Map.Entry<String, Long>> iterator = this.lastSeenTick.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Long> entry = iterator.next();
            if (currentTick - entry.getValue() > ENTRY_TTL_TICKS) {
                iterator.remove();
            }
        }
        while (this.lastSeenTick.size() > CACHE_MAX_SIZE) {
            String oldest = this.lastSeenTick.keySet().iterator().next();
            this.lastSeenTick.remove(oldest);
        }
    }
}
