package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class AnimalHoneyTracker {
    static final int HONEY_MAX_LEVEL = 5;
    static final int HONEY_FULL_LEVEL = 5;
    static final int CAMPFIRE_CHECK_BELOW = 5;
    static final double HARVEST_SCAN_RADIUS = 32.0D;

    private final Map<BlockPos, Integer> honeyLevels = new HashMap<>();

    int trackHoneyLevel(BlockPos beehivePos, ServerWorld world) {
        if (beehivePos == null) {
            return 0;
        }
        if (world == null) {
            return honeyLevels.getOrDefault(beehivePos.toImmutable(), 0);
        }
        int syntheticLevel = Math.floorMod(beehivePos.getX() + beehivePos.getZ(), HONEY_MAX_LEVEL + 1);
        honeyLevels.put(beehivePos.toImmutable(), syntheticLevel);
        return syntheticLevel;
    }

    int trackHoneyLevel(BlockPos beehivePos, int level) {
        if (beehivePos == null) {
            return 0;
        }
        int normalized = Math.max(0, Math.min(HONEY_MAX_LEVEL, level));
        honeyLevels.put(beehivePos.toImmutable(), normalized);
        return normalized;
    }

    boolean isReadyForHarvest(BlockPos beehivePos) {
        if (beehivePos == null) {
            return false;
        }
        return honeyLevels.getOrDefault(beehivePos.toImmutable(), 0) >= HONEY_FULL_LEVEL;
    }

    String emitCode(BlockPos beehivePos) {
        int level = beehivePos == null ? 0 : honeyLevels.getOrDefault(beehivePos.toImmutable(), 0);
        return "animal:honey:level=" + level + ":ready=" + (level >= HONEY_MAX_LEVEL);
    }
}
