package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import dev.aicompanion.mod.AiCompanionMod;

public final class ResourceDepletionTracker {
    static final int MAX_TRACKED_ZONES = 64;
    static final long DEPLETION_COOLDOWN_TICKS = 72000L;
    static final int ZONE_RADIUS = 16;
    static final double DEPLETION_THRESHOLD = 0.8D;

    record DepletionZone(BlockPos center, int radius, String resourceType, double depletionRatio, long lastUpdatedTick) {}

    private final Map<Long, DepletionZone> zones = new LinkedHashMap<>();

    void trackDepletion(BlockPos center, String resourceType, int found, int expected, long gameTick) {
        try {
            if (center == null || resourceType == null || expected <= 0) {
                return;
            }
            double ratio = 1.0D - ((double) Math.max(0, found) / expected);
            long key = center.asLong();
            zones.put(key, new DepletionZone(center, ZONE_RADIUS, resourceType, ratio, gameTick));
            pruneOldZones(gameTick);
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[ResourceDepletionTracker] Swallowed exception", ignored);
        }
    }

    boolean isDepleted(BlockPos position, String resourceType) {
        try {
            if (position == null || resourceType == null) {
                return false;
            }
            for (DepletionZone zone : zones.values()) {
                if (zone.resourceType().equals(resourceType)
                    && zone.depletionRatio() >= DEPLETION_THRESHOLD
                    && position.isWithinDistance(zone.center(), zone.radius())) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    List<DepletionZone> getDepletedZones(String resourceType) {
        try {
            List<DepletionZone> result = new ArrayList<>();
            for (DepletionZone zone : zones.values()) {
                if (zone.depletionRatio() >= DEPLETION_THRESHOLD
                    && (resourceType == null || zone.resourceType().equals(resourceType))) {
                    result.add(zone);
                }
            }
            return result;
        } catch (Exception e) {
            return List.of();
        }
    }

    BlockPos suggestNewLocation(BlockPos current, String resourceType) {
        try {
            if (current == null) {
                return BlockPos.ORIGIN;
            }
            int offsetX = ZONE_RADIUS * 2;
            int offsetZ = ZONE_RADIUS * 2;
            BlockPos candidate = current.add(offsetX, 0, offsetZ);
            if (!isDepleted(candidate, resourceType)) {
                return candidate;
            }
            candidate = current.add(-offsetX, 0, offsetZ);
            if (!isDepleted(candidate, resourceType)) {
                return candidate;
            }
            candidate = current.add(offsetX, 0, -offsetZ);
            if (!isDepleted(candidate, resourceType)) {
                return candidate;
            }
            return current.add(-offsetX, 0, -offsetZ);
        } catch (Exception e) {
            return current != null ? current : BlockPos.ORIGIN;
        }
    }

    String emitCode(BlockPos position, String resourceType) {
        if (isDepleted(position, resourceType)) {
            return "depletion:depleted:resource=" + resourceType;
        }
        return "depletion:available:resource=" + resourceType;
    }

    int trackedZoneCount() {
        return zones.size();
    }

    private void pruneOldZones(long gameTick) {
        if (zones.size() <= MAX_TRACKED_ZONES) {
            return;
        }
        Iterator<Map.Entry<Long, DepletionZone>> iterator = zones.entrySet().iterator();
        while (iterator.hasNext() && zones.size() > MAX_TRACKED_ZONES) {
            Map.Entry<Long, DepletionZone> entry = iterator.next();
            if (gameTick - entry.getValue().lastUpdatedTick() > DEPLETION_COOLDOWN_TICKS) {
                iterator.remove();
            }
        }
        while (zones.size() > MAX_TRACKED_ZONES && zones.entrySet().iterator().hasNext()) {
            zones.entrySet().iterator().next();
            zones.entrySet().iterator().remove();
        }
    }
}
