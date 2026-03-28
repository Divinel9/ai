package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import dev.aicompanion.mod.AiCompanionMod;

public final class ResourceRenewableTracker {
    static final long TREE_REGROWTH_TICKS = 72000L;
    static final long CROP_CYCLE_TICKS = 24000L;
    static final long ANIMAL_BREED_COOLDOWN_TICKS = 6000L;
    static final int MAX_TRACKED_SOURCES = 128;

    record RenewableSource(BlockPos position, String resourceType, long lastHarvestedTick, long renewalPeriodTicks) {}

    private final Map<Long, RenewableSource> sources = new LinkedHashMap<>();

    void trackHarvest(BlockPos position, String resourceType, long gameTick) {
        try {
            if (position == null || resourceType == null) {
                return;
            }
            long renewalPeriod = estimateRenewalPeriod(resourceType);
            sources.put(position.asLong(), new RenewableSource(position, resourceType, gameTick, renewalPeriod));
            if (sources.size() > MAX_TRACKED_SOURCES) {
                sources.entrySet().iterator().remove();
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[ResourceRenewableTracker] Swallowed exception", ignored);
        }
    }

    boolean isReady(BlockPos position, long currentTick) {
        try {
            if (position == null) {
                return false;
            }
            RenewableSource source = sources.get(position.asLong());
            if (source == null) {
                return true;
            }
            return (currentTick - source.lastHarvestedTick()) >= source.renewalPeriodTicks();
        } catch (Exception e) {
            return false;
        }
    }

    long ticksUntilReady(BlockPos position, long currentTick) {
        try {
            if (position == null) {
                return 0L;
            }
            RenewableSource source = sources.get(position.asLong());
            if (source == null) {
                return 0L;
            }
            long elapsed = currentTick - source.lastHarvestedTick();
            return Math.max(0L, source.renewalPeriodTicks() - elapsed);
        } catch (Exception e) {
            return 0L;
        }
    }

    Map<String, Integer> countReadySources(long currentTick) {
        try {
            Map<String, Integer> counts = new LinkedHashMap<>();
            for (RenewableSource source : sources.values()) {
                if ((currentTick - source.lastHarvestedTick()) >= source.renewalPeriodTicks()) {
                    counts.merge(source.resourceType(), 1, Integer::sum);
                }
            }
            return Map.copyOf(counts);
        } catch (Exception e) {
            return Map.of();
        }
    }

    String emitCode(BlockPos position, long currentTick) {
        if (isReady(position, currentTick)) {
            return "renewable:ready";
        }
        long remaining = ticksUntilReady(position, currentTick);
        return "renewable:waiting:ticks=" + remaining;
    }

    int trackedSourceCount() {
        return sources.size();
    }

    private long estimateRenewalPeriod(String resourceType) {
        if (resourceType == null) {
            return CROP_CYCLE_TICKS;
        }
        String lower = resourceType.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("log") || lower.contains("wood") || lower.contains("tree")) {
            return TREE_REGROWTH_TICKS;
        }
        if (lower.contains("wheat") || lower.contains("carrot") || lower.contains("potato") || lower.contains("beetroot")) {
            return CROP_CYCLE_TICKS;
        }
        if (lower.contains("cow") || lower.contains("pig") || lower.contains("chicken") || lower.contains("sheep")) {
            return ANIMAL_BREED_COOLDOWN_TICKS;
        }
        return CROP_CYCLE_TICKS;
    }
}
