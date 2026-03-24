package dev.aicompanion.mod.gather;

import java.util.List;

final class UtilityLightPlacer {
    static final int MIN_SAFE_LIGHT = 7;
    static final int TORCH_SPACING = 7;
    static final int LANTERN_SPACING = 8;

    boolean shouldPlaceLight(int lightLevel, int areaSize) {
        return Math.max(0, lightLevel) <= MIN_SAFE_LIGHT && Math.max(0, areaSize) > 0;
    }

    List<String> getOptimalPositions(int areaWidth, int areaDepth) {
        int safeWidth = Math.max(1, areaWidth);
        int safeDepth = Math.max(1, areaDepth);
        java.util.ArrayList<String> positions = new java.util.ArrayList<>();
        for (int x = 0; x < safeWidth; x += TORCH_SPACING) {
            for (int z = 0; z < safeDepth; z += TORCH_SPACING) {
                positions.add(x + "," + z);
            }
        }
        return List.copyOf(positions);
    }

    int getTorchCount(int area) {
        return Math.max(1, (int) Math.ceil(Math.max(0, area) / 144.0D));
    }

    String getLightType(boolean isOutdoor, boolean isWaterproof) {
        if (isWaterproof) {
            return "sea_lantern";
        }
        return isOutdoor ? "lantern" : "torch";
    }

    int torchesToPlace(int lightLevel, int radius) {
        if (lightLevel >= 8) {
            return 0;
        }
        int deficit = 8 - Math.max(0, lightLevel);
        return Math.max(1, Math.min(Math.max(1, radius / 2), deficit + 1));
    }

    String emitCode(int placed, int radius) {
        return "utility:light:placed=" + Math.max(0, placed) + ":radius=" + Math.max(0, radius);
    }

    String emitCode(int placed, int lightLevel, String type) {
        return "utility:light:placed=" + Math.max(0, placed)
            + ":light_level=" + Math.max(0, lightLevel)
            + ":type=" + (type == null || type.isBlank() ? "torch" : type);
    }
}
