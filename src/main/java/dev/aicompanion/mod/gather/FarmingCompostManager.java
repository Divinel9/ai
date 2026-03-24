package dev.aicompanion.mod.gather;

final class FarmingCompostManager {
    static final double COMPOST_SCAN_RADIUS = 16.0D;
    static final double COMPOST_EFFICIENCY_MIN = 0.3D;
    static final int BONE_MEAL_OUTPUT_LEVEL = 7;

    int produce(int weeds, int surplusCropCount) {
        int compostables = Math.max(0, weeds) + Math.max(0, surplusCropCount / 8);
        return Math.max(0, compostables / 4);
    }

    double evaluateCompostMaterial(String itemType) {
        if (itemType == null || itemType.isBlank()) {
            return 0.0D;
        }
        return switch (itemType.toLowerCase(java.util.Locale.ROOT)) {
            case "seeds", "beetroot_seeds", "sapling" -> 0.3D;
            case "wheat", "carrot", "potato" -> 0.65D;
            case "hay_block", "bread", "pumpkin_pie" -> 0.85D;
            default -> 0.1D;
        };
    }

    String planFertilizerUsage(String fieldId) {
        String normalizedField = fieldId == null || fieldId.isBlank() ? "field" : fieldId.toLowerCase(java.util.Locale.ROOT);
        return "farm:fertilizer:field=" + normalizedField + ":mode=targeted";
    }

    String emitCode(int produced) {
        return "farm:compost:produced=" + Math.max(0, produced);
    }

    int expectedBoneMealOutput(int composterLevel) {
        return Math.max(0, composterLevel >= BONE_MEAL_OUTPUT_LEVEL ? 1 : 0);
    }

    boolean shouldUseForCompost(String itemType) {
        return evaluateCompostMaterial(itemType) >= COMPOST_EFFICIENCY_MIN;
    }
}
