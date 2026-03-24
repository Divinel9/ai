package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilityCompassManager {
    String direction(BlockPos from, BlockPos to) {
        if (from == null || to == null) {
            return "unknown";
        }
        int dx = to.getX() - from.getX();
        int dz = to.getZ() - from.getZ();
        if (Math.abs(dx) >= Math.abs(dz)) {
            return dx >= 0 ? "east" : "west";
        }
        return dz >= 0 ? "south" : "north";
    }

    int distance(BlockPos from, BlockPos to) {
        if (from == null || to == null) {
            return 0;
        }
        return (int) Math.round(Math.sqrt(from.getSquaredDistance(to)));
    }

    String emitCode(String targetType, String direction) {
        String normalizedTarget = targetType == null || targetType.isBlank() ? "home" : targetType.toLowerCase(Locale.ROOT);
        String normalizedDirection = direction == null || direction.isBlank() ? "unknown" : direction.toLowerCase(Locale.ROOT);
        return "utility:compass:target=" + normalizedTarget + ":direction=" + normalizedDirection;
    }

    String emitCode(String targetType, String direction, String context, int failureCount) {
        String normalizedTarget = targetType == null || targetType.isBlank() ? "home" : targetType.toLowerCase(Locale.ROOT);
        String normalizedDirection = direction == null || direction.isBlank() ? "unknown" : direction.toLowerCase(Locale.ROOT);
        String normalizedContext = context == null || context.isBlank() ? "utility" : context.toLowerCase(Locale.ROOT);
        return "utility:compass:target=" + normalizedTarget
            + ":direction=" + normalizedDirection
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + compassMode(normalizedContext)
            + ":focus=" + compassFocus(normalizedContext);
    }

    private String compassMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "retreat";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "reacquire";
        }
        if (containsAny(context, "night", "sleep", "bed")) {
            return "homebound";
        }
        return "guide";
    }

    private String compassFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "resources";
        }
        return "navigation";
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
}
