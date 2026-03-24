package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalSlimeResponse {
    static final int SLIME_LARGE_SIZE = 4;

    String respondToSlime(int size, BlockPos slimePos) {
        { String __r = respondToSlime(size, slimePos, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String respondToSlime(int size, BlockPos slimePos, String context, int failureCount) {
        BlockPos safeSlimePos = slimePos == null ? BlockPos.ORIGIN : slimePos;
        String action = size >= SLIME_LARGE_SIZE ? "backstep" : "cleanup";
        String normalizedContext = normalize(context);
        return "survival:slime:size=" + Math.max(0, size)
            + ":action=" + action
            + ":pos=" + safeSlimePos.getX() + "," + safeSlimePos.getY() + "," + safeSlimePos.getZ()
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + threatMode(normalizedContext, action)
            + ":focus=" + threatFocus(normalizedContext);
    }

    private String threatMode(String context, String action) {
        if ("backstep".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "clear";
    }

    private String threatFocus(String context) {
        if (containsAny(context, "slime", "swamp")) {
            return "mob";
        }
        return "cleanup";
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
