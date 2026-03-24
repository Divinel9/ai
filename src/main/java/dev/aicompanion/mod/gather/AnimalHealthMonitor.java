package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class AnimalHealthMonitor {
    static final long HEALTH_CHECK_INTERVAL = 100L;
    static final double LOW_HEALTH_THRESHOLD = 0.3D;
    static final boolean DAMAGE_SOURCE_TRACK = true;

    boolean isLowHealth(double healthPct) {
        return healthPct <= LOW_HEALTH_THRESHOLD;
    }

    String damageSource(boolean fire, boolean fall, boolean hostile) {
        if (hostile) {
            return "hostile";
        }
        if (fire) {
            return "fire";
        }
        if (fall) {
            return "fall";
        }
        return "unknown";
    }

    String emitCode(String animalType, double healthPct, BlockPos pos) {
        BlockPos normalizedPos = pos == null ? BlockPos.ORIGIN : pos;
        int hp = (int) Math.round(Math.max(0.0D, healthPct) * 100.0D);
        return "animal:health_low:type=" + normalize(animalType)
            + ":hp=" + hp
            + ":pos=" + normalizedPos.getX() + "," + normalizedPos.getY() + "," + normalizedPos.getZ();
    }

    String emitDamageCode(String animalType, String source, double healthPct) {
        return "animal:health_damage:type=" + normalize(animalType)
            + ":source=" + normalize(source)
            + ":hp=" + (int) Math.round(Math.max(0.0D, healthPct) * 100.0D);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "animal" : value.toLowerCase(Locale.ROOT);
    }
}
