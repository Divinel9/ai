package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class AnimalPenLightingManager {
    static final int MIN_SAFE_LIGHT = 8;
    static final int MIN_LIGHT_LEVEL = 8;

    boolean needsLighting(int lightLevel) {
        return lightLevel < MIN_SAFE_LIGHT;
    }

    int checkLighting(BlockPos penMin, BlockPos penMax, ServerWorld world) {
        if (penMin == null || penMax == null || world == null) {
            return 0;
        }
        int minLight = Integer.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(penMin, penMax)) {
            minLight = Math.min(minLight, world.getLightLevel(pos));
        }
        return minLight == Integer.MAX_VALUE ? 0 : minLight;
    }

    int torchesNeeded(int lightLevel, int area) {
        if (!needsLighting(lightLevel)) {
            return 0;
        }
        int deficit = MIN_SAFE_LIGHT - Math.max(0, lightLevel);
        return Math.max(1, Math.min(Math.max(1, area / 8), deficit));
    }

    String emitCode(String penId, int lightLevel, int torchesNeeded) {
        return "animal:pen_light:pen=" + normalize(penId)
            + ":light=" + Math.max(0, lightLevel)
            + ":torches=" + Math.max(0, torchesNeeded);
    }

    private String normalize(String penId) {
        return penId == null || penId.isBlank() ? "primary" : penId.toLowerCase(Locale.ROOT);
    }
}
