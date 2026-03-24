package dev.aicompanion.mod.gather;

import java.util.Locale;

final class FarmingFertilizer {
    static final String FERTILIZER_BONEMEAL = "bonemeal";
    static final String FERTILIZER_COMPOST = "compost";

    int compost(String item, int count) {
        return Math.max(0, count) / 8;
    }

    boolean shouldCompost(String item, int count) {
        return compost(item, count) > 0;
    }

    boolean canFertilize(String cropType, int boneMealCount) {
        return cropType != null && !cropType.isBlank() && Math.max(0, boneMealCount) > 0;
    }

    double getGrowthMultiplier(String fertilizerType) {
        String safeType = fertilizerType == null ? "" : fertilizerType.toLowerCase(Locale.ROOT);
        return switch (safeType) {
            case FERTILIZER_COMPOST -> 1.15D;
            case FERTILIZER_BONEMEAL -> 1.35D;
            default -> 1.0D;
        };
    }

    int calculateNeeded(int cropCount, String fertilizerType) {
        int normalizedCropCount = Math.max(0, cropCount);
        return FERTILIZER_COMPOST.equalsIgnoreCase(fertilizerType)
            ? (int) Math.ceil(normalizedCropCount / 4.0D)
            : normalizedCropCount;
    }

    String emitCode(String item, int boneMeal) {
        return "farm:compost:input=" + (item == null || item.isBlank() ? "item" : item.toLowerCase(Locale.ROOT))
            + ":bonemeal=" + Math.max(0, boneMeal);
    }

    String emitCode(String fertilizer, int used, int cropCount) {
        return "farm:fertilizer:type=" + (fertilizer == null || fertilizer.isBlank() ? FERTILIZER_BONEMEAL : fertilizer.toLowerCase(Locale.ROOT))
            + ":used=" + Math.max(0, used)
            + ":crops=" + Math.max(0, cropCount);
    }
}
