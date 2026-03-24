package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class GatherStringSupport {
    static String normalize(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.toLowerCase(Locale.ROOT);
    }

    static String pos(BlockPos pos) {
        BlockPos safePos = pos == null ? BlockPos.ORIGIN : pos;
        return safePos.getX() + "," + safePos.getY() + "," + safePos.getZ();
    }

    static String ratio(double value) {
        return String.format(Locale.ROOT, "%.2f", Math.max(0.0D, value));
    }

    private GatherStringSupport() {
    }
}
