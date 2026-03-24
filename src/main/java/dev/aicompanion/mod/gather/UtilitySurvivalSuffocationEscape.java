package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalSuffocationEscape {
    static final int ESCAPE_SCAN_RADIUS = 3;

    String planSuffocationEscape(BlockPos currentPos, ServerWorld world) {
        { String __r = planSuffocationEscape(currentPos, world, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String planSuffocationEscape(BlockPos currentPos, ServerWorld world, String context, int failureCount) {
        BlockPos safePos = currentPos == null ? BlockPos.ORIGIN : currentPos;
        BlockPos target = safePos.up();
        String normalizedContext = normalize(context);
        return "survival:suffocation:from=" + safePos.getX() + "," + safePos.getY() + "," + safePos.getZ()
            + ":escape=" + target.getX() + "," + target.getY() + "," + target.getZ()
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + suffocationMode(normalizedContext)
            + ":focus=" + suffocationFocus(normalizedContext);
    }

    private String suffocationMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "escape";
    }

    private String suffocationFocus(String context) {
        if (containsAny(context, "trap", "escape", "suffocation")) {
            return "escape";
        }
        return "space";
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
