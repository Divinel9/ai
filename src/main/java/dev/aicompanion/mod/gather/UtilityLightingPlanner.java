package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class UtilityLightingPlanner {
    static final int LANTERN_LIGHT_LEVEL = 15;

    String planLighting(BlockPos areaMin, BlockPos areaMax, String lightType) {
        BlockPos min = areaMin == null ? BlockPos.ORIGIN : areaMin;
        BlockPos max = areaMax == null ? BlockPos.ORIGIN : areaMax;
        int placements = Math.max(1, ((Math.abs(max.getX() - min.getX()) + 1) * (Math.abs(max.getZ() - min.getZ()) + 1)) / 16);
        return "utility:lighting:type=" + normalize(lightType) + ":count=" + placements + ":level=" + LANTERN_LIGHT_LEVEL;
    }

    String planLighting(BlockPos areaMin, BlockPos areaMax, String lightType, String context, int failureCount) {
        BlockPos min = areaMin == null ? BlockPos.ORIGIN : areaMin;
        BlockPos max = areaMax == null ? BlockPos.ORIGIN : areaMax;
        int placements = Math.max(1, ((Math.abs(max.getX() - min.getX()) + 1) * (Math.abs(max.getZ() - min.getZ()) + 1)) / 16);
        String normalizedContext = normalize(context);
        return "utility:lighting:type="
            + normalize(lightType)
            + ":count="
            + placements
            + ":level="
            + LANTERN_LIGHT_LEVEL
            + ":pressure="
            + Math.max(0, failureCount)
            + ":mode="
            + lightingMode(normalizedContext)
            + ":focus="
            + lightingFocus(normalizedContext);
    }

    private String lightingMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "secure";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        if (containsAny(context, "night", "sleep", "bed")) {
            return "night_watch";
        }
        return "expand";
    }

    private String lightingFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "resources";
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
        return value == null || value.isBlank() ? "torch" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
