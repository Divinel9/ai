package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class UtilitySurvivalMagmaCubeResponse {
    static final int MAGMA_CUBE_LARGE_SIZE = 4;

    String respondToMagmaCube(int size, BlockPos cubePos) {
        { String __r = respondToMagmaCube(size, cubePos, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String respondToMagmaCube(int size, BlockPos cubePos, String context, int failureCount) {
        BlockPos safeCubePos = cubePos == null ? BlockPos.ORIGIN : cubePos;
        String action = size >= MAGMA_CUBE_LARGE_SIZE ? "kite" : "clear";
        String normalizedContext = normalize(context);
        return "survival:magma_cube:size=" + Math.max(0, size)
            + ":action=" + action
            + ":pos=" + safeCubePos.getX() + "," + safeCubePos.getY() + "," + safeCubePos.getZ()
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + threatMode(normalizedContext, action)
            + ":focus=" + threatFocus(normalizedContext);
    }

    private String threatMode(String context, String action) {
        if ("kite".equals(action) || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "clear";
    }

    private String threatFocus(String context) {
        if (containsAny(context, "nether", "magma", "fire")) {
            return "nether";
        }
        return "mob";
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
