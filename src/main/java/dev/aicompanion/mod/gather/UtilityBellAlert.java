package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class UtilityBellAlert {
    static final int BELL_ALERT_RADIUS = 32;

    String ringBell(BlockPos bellPos, String reason) {
        BlockPos pos = bellPos == null ? BlockPos.ORIGIN : bellPos;
        return "utility:bell:ring=" + pos.getX() + "," + pos.getY() + "," + pos.getZ() + ":reason=" + normalize(reason);
    }

    String detectBellRange(BlockPos bellPos, int radius) {
        BlockPos pos = bellPos == null ? BlockPos.ORIGIN : bellPos;
        return "utility:bell:range=" + Math.min(BELL_ALERT_RADIUS, Math.max(0, radius)) + ":center=" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "alert" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
