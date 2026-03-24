package dev.aicompanion.mod.observation.config;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ObservationConfig {
    private static final int GROUP_COUNT = 10;
    private static final int BASE_INTERVAL_TICKS = 10;
    private static final int PRIORITY_GROUP_INTERVAL = 5;
    private static final int SHARED_DATA_TYPES = 5;
    private static final int PRIVATE_DATA_TYPES = 3;
    private static final int DATA_ISOLATION_CHECK_INTERVAL = 50;
    private static final int OBSERVE_OTHERS_PERMISSION_LEVEL = 2;
    private static final boolean OBSERVE_OTHERS_DEFAULT = false;
    private static final int OBSERVED_DATA_LIMIT = 3;
    private static final int MAX_COMPANIONS_PER_SERVER = 10;
    private static final int MAX_COMPANIONS_PER_PLAYER = 1;
    private static final int PERFORMANCE_CHECK_INTERVAL = 1200;
    private static final double MEMORY_WARNING_THRESHOLD_MB = 200.0D;
    private static final double MEMORY_CRITICAL_THRESHOLD_MB = 400.0D;
    private static final double CACHE_SHRINK_RATIO = 0.5D;
    private static final long CONFIG_SYNC_INTERVAL = 6000L;
    private static final int CONFIG_VERSION_KEY = 1;
    private static final boolean ADMIN_OVERRIDE_ENABLED = true;
    private static final int DEFAULT_SCAN_RADIUS = 32;
    private static final int DEFAULT_SCAN_INTERVAL = 20;
    private static final int DEFAULT_PRIORITY_THRESHOLD = 10;
    private static final int MIN_SCAN_RADIUS = 8;
    private static final int MAX_SCAN_RADIUS = 64;
    private final Set<String> sharedTypes = new LinkedHashSet<>();
    private final Set<String> privateTypes = new LinkedHashSet<>();
    private final Map<String, Boolean> enabled = new HashMap<>();
    private final Map<UUID, Map<String, Boolean>> playerEnabled = new LinkedHashMap<>();
    private final Map<String, DetectorSchedule> schedules = new HashMap<>();
    private final Map<String, String> serverConfig = new LinkedHashMap<>();
    private int scanRadius = DEFAULT_SCAN_RADIUS;
    private int scanInterval = DEFAULT_SCAN_INTERVAL;
    private int priorityThreshold = DEFAULT_PRIORITY_THRESHOLD;

    public ObservationConfig() {
        registerSharedType("weather");
        registerSharedType("terrain");
        registerSharedType("hazard");
        registerSharedType("biome");
        registerSharedType("time");
        registerPrivateType("inventory");
        registerPrivateType("command");
        registerPrivateType("relationship");
        this.serverConfig.put("config_version", Integer.toString(CONFIG_VERSION_KEY));
    }

    public void setEnabled(String observationType, boolean value) {
        String normalized = normalizeType(observationType);
        if (normalized.isEmpty()) {
            return;
        }
        this.enabled.put(normalized, value);
    }

    public boolean isEnabled(String observationType) {
        String normalized = normalizeType(observationType);
        if (normalized.isEmpty()) {
            return true;
        }
        return this.enabled.getOrDefault(normalized, true);
    }

    public void registerSharedType(String observationType) {
        String normalized = normalizeType(observationType);
        if (normalized.isEmpty()) {
            return;
        }
        if (this.sharedTypes.size() < SHARED_DATA_TYPES || this.sharedTypes.contains(normalized)) {
            this.sharedTypes.add(normalized);
            this.privateTypes.remove(normalized);
        }
    }

    public void registerPrivateType(String observationType) {
        String normalized = normalizeType(observationType);
        if (normalized.isEmpty()) {
            return;
        }
        if (this.privateTypes.size() < PRIVATE_DATA_TYPES || this.privateTypes.contains(normalized)) {
            this.privateTypes.add(normalized);
            this.sharedTypes.remove(normalized);
        }
    }

    public boolean isSharedType(String observationType) {
        return this.sharedTypes.contains(normalizeType(observationType));
    }

    public boolean isPrivateType(String observationType) {
        return this.privateTypes.contains(normalizeType(observationType));
    }

    public void setPlayerEnabled(UUID playerId, String observationType, boolean value) {
        String normalized = normalizeType(observationType);
        if (playerId == null || normalized.isEmpty()) {
            return;
        }
        if (isSharedType(normalized)) {
            setEnabled(normalized, value);
            return;
        }
        this.playerEnabled.computeIfAbsent(playerId, ignored -> new LinkedHashMap<>()).put(normalized, value);
    }

    public boolean isEnabledForPlayer(UUID playerId, String observationType) {
        String normalized = normalizeType(observationType);
        if (playerId == null || normalized.isEmpty() || isSharedType(normalized)) {
            return isEnabled(normalized);
        }
        return this.playerEnabled.getOrDefault(playerId, Map.of()).getOrDefault(normalized, isEnabled(normalized));
    }

    public boolean shouldShareObservation(UUID sourcePlayerId, UUID targetPlayerId, String observationType) {
        String normalized = normalizeType(observationType);
        if (normalized.isEmpty()) {
            return true;
        }
        if (isSharedType(normalized)) {
            return true;
        }
        return sourcePlayerId != null && sourcePlayerId.equals(targetPlayerId);
    }

    public String cacheScopeKey(String detectorId, UUID playerId, String observationType) {
        String normalizedDetector = detectorId == null || detectorId.isBlank() ? "detector" : detectorId;
        if (isSharedType(observationType) || playerId == null) {
            return normalizedDetector + ":scope=shared";
        }
        return normalizedDetector + ":scope=player:" + playerId;
    }

    public boolean shouldIsolationCheck(long tick) {
        return tick >= 0L && tick % DATA_ISOLATION_CHECK_INTERVAL == 0L;
    }

    public String isolationSummary() {
        return "observation:isolation:shared=" + this.sharedTypes.size()
            + ":private=" + this.privateTypes.size()
            + ":players=" + this.playerEnabled.size();
    }

    public boolean canObserveOtherPlayer(int permissionLevel, boolean ownerApproved, int requestedDataPoints) {
        if (!OBSERVE_OTHERS_DEFAULT && !ownerApproved) {
            return false;
        }
        return permissionLevel >= OBSERVE_OTHERS_PERMISSION_LEVEL && requestedDataPoints <= OBSERVED_DATA_LIMIT;
    }

    public boolean canRegisterCompanion(int serverCompanionCount, int playerCompanionCount) {
        return Math.max(0, serverCompanionCount) < MAX_COMPANIONS_PER_SERVER
            && Math.max(0, playerCompanionCount) < MAX_COMPANIONS_PER_PLAYER;
    }

    public boolean shouldPerformanceCheck(long tick) {
        return tick >= 0L && tick % PERFORMANCE_CHECK_INTERVAL == 0L;
    }

    public String applyMemoryPressure(double usedMb) {
        double safeUsedMb = Math.max(0.0D, usedMb);
        if (safeUsedMb >= MEMORY_CRITICAL_THRESHOLD_MB) {
            this.scanRadius = Math.max(MIN_SCAN_RADIUS, (int) Math.round(this.scanRadius * CACHE_SHRINK_RATIO));
            this.scanInterval = Math.max(DEFAULT_SCAN_INTERVAL, this.scanInterval * 2);
            this.priorityThreshold = Math.max(DEFAULT_PRIORITY_THRESHOLD, this.priorityThreshold + 5);
            return "observation:memory_pressure:level=critical";
        }
        if (safeUsedMb >= MEMORY_WARNING_THRESHOLD_MB) {
            this.scanRadius = Math.max(MIN_SCAN_RADIUS, (int) Math.round(this.scanRadius * 0.75D));
            this.scanInterval = Math.max(DEFAULT_SCAN_INTERVAL, this.scanInterval + 10);
            this.priorityThreshold = Math.max(DEFAULT_PRIORITY_THRESHOLD, this.priorityThreshold + 2);
            return "observation:memory_pressure:level=warning";
        }
        return "observation:memory_pressure:level=normal";
    }

    public double cacheShrinkFactor(double usedMb) {
        double safeUsedMb = Math.max(0.0D, usedMb);
        if (safeUsedMb >= MEMORY_CRITICAL_THRESHOLD_MB) {
            return CACHE_SHRINK_RATIO;
        }
        if (safeUsedMb >= MEMORY_WARNING_THRESHOLD_MB) {
            return 0.75D;
        }
        return 1.0D;
    }

    public boolean shouldSyncServerConfig(long tick) {
        return tick >= 0L && tick % CONFIG_SYNC_INTERVAL == 0L;
    }

    public void applyServerConfig(Map<String, String> config, boolean adminOverride) {
        if (config == null || config.isEmpty() || !ADMIN_OVERRIDE_ENABLED || !adminOverride) {
            return;
        }
        config.forEach((key, value) -> {
            if (key != null && !key.isBlank() && value != null && !value.isBlank()) {
                this.serverConfig.put(key, value);
            }
        });
    }

    public String serverConfigValue(String key, String fallback) {
        if (key == null || key.isBlank()) {
            return fallback;
        }
        return this.serverConfig.getOrDefault(key, fallback);
    }

    public Map<String, String> serverConfigSnapshot() {
        return Map.copyOf(this.serverConfig);
    }

    public int getScanRadius() {
        return this.scanRadius;
    }

    public int getScanInterval() {
        return this.scanInterval;
    }

    public int getPriorityThreshold() {
        return this.priorityThreshold;
    }

    public void setCustomRadius(int radius) {
        this.scanRadius = Math.max(MIN_SCAN_RADIUS, Math.min(MAX_SCAN_RADIUS, radius));
    }

    public void registerSchedule(String detectorId, int group, int offset, boolean priority) {
        if (detectorId == null || detectorId.isBlank()) {
            return;
        }
        int safeGroup = Math.max(0, Math.min(GROUP_COUNT - 1, group));
        int interval = priority ? PRIORITY_GROUP_INTERVAL : BASE_INTERVAL_TICKS * Math.max(1, safeGroup == 0 ? 1 : safeGroup);
        int safeOffset = Math.max(0, offset % Math.max(1, interval));
        this.schedules.put(detectorId, new DetectorSchedule(interval, safeOffset));
    }

    public boolean shouldRun(String detectorId, long tick) {
        if (detectorId == null || detectorId.isBlank()) {
            return true;
        }
        DetectorSchedule schedule = this.schedules.get(detectorId);
        if (schedule == null) {
            return tick % Math.max(1, this.scanInterval) == 0L;
        }
        return tick % schedule.intervalTicks() == schedule.offsetTicks();
    }

    public int getCacheWindow(String detectorId) {
        DetectorSchedule schedule = detectorId == null ? null : this.schedules.get(detectorId);
        return schedule == null ? this.scanInterval : schedule.intervalTicks();
    }

    private static String normalizeType(String observationType) {
        return observationType == null ? "" : observationType.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private record DetectorSchedule(int intervalTicks, int offsetTicks) {
        private DetectorSchedule {
            intervalTicks = Math.max(1, intervalTicks);
            offsetTicks = Math.max(0, Math.min(intervalTicks - 1, offsetTicks));
        }
    }
}
