package dev.aicompanion.mod.gather;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class FarmingRainBonusDetector {
    static final double RAIN_BONUS_MULTIPLIER = 1.25D;

    double detectRainBonus(ServerWorld world, BlockPos fieldPos) {
        if (world == null || fieldPos == null) {
            return 1.0D;
        }
        return world.isRaining() && world.isSkyVisible(fieldPos.up()) ? RAIN_BONUS_MULTIPLIER : 1.0D;
    }

    double detectRainBonus(boolean raining, boolean exposedToSky) {
        return raining && exposedToSky ? RAIN_BONUS_MULTIPLIER : 1.0D;
    }

    String emitCode(double multiplier) {
        return "farm:rain_bonus:multiplier=" + String.format(java.util.Locale.ROOT, "%.2f", Math.max(0.0D, multiplier));
    }
}
