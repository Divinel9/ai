package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalPerimeterTorch {
    static final int TORCH_SPACING = 6;

    String planPerimeterTorches(BlockPos center, int radius, int interval) {
        { String __r = planPerimeterTorches(center, radius, interval, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String planPerimeterTorches(BlockPos center, int radius, int interval, String context, int failureCount) {
        BlockPos safeCenter = center == null ? BlockPos.ORIGIN : center;
        int safeRadius = Math.max(1, radius);
        int safeInterval = Math.max(1, interval);
        int torches = Math.max(4, (safeRadius * 8) / safeInterval);
        String normalizedContext = normalize(context);
        return "survival:perimeter_torch:center=" + safeCenter.getX() + "," + safeCenter.getY() + "," + safeCenter.getZ()
            + ":torches=" + torches
            + ":interval=" + safeInterval
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + torchMode(normalizedContext, torches)
            + ":focus=" + torchFocus(normalizedContext);
    }

    private String torchMode(String context, int torches) {
        if (torches > 8 && containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "secure";
    }

    private String torchFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed", "phantom")) {
            return "spawnproof";
        }
        if (containsAny(context, "hostile", "raid", "warden")) {
            return "defense";
        }
        return "lighting";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "survival" : value.toLowerCase(Locale.ROOT);
    }
}
