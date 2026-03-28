package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilityFurnaceSelector {
    static final double BLAST_FURNACE_SPEED = 2.0D;
    static final double SMOKER_SPEED = 2.0D;

    // TODO: Replace hardcoded food detection with Item.getFoodComponent() check.
    boolean isFoodItem(String itemType) {
        String normalized = normalize(itemType);
        return normalized.contains("beef")
            || normalized.contains("chicken")
            || normalized.contains("pork")
            || normalized.contains("mutton")
            || normalized.contains("fish")
            || normalized.contains("potato");
    }

    String selectFurnaceType(String itemType, int quantity) {
        String normalized = normalize(itemType);
        if (isFoodItem(normalized)) {
            return "utility:furnace_select:item=" + normalized + ":type=smoker:count=" + Math.max(0, quantity);
        }
        if (normalized.contains("ore") || normalized.contains("iron") || normalized.contains("gold")) {
            return "utility:furnace_select:item=" + normalized + ":type=blast_furnace:count=" + Math.max(0, quantity);
        }
        return "utility:furnace_select:item=" + normalized + ":type=furnace:count=" + Math.max(0, quantity);
    }

    String select(String itemType, int quantity) {
        return selectFurnaceType(itemType, quantity);
    }

    double getSmeltSpeed(String furnaceType) {
        String normalized = normalize(furnaceType);
        if ("blast_furnace".equals(normalized)) {
            return BLAST_FURNACE_SPEED;
        }
        if ("smoker".equals(normalized)) {
            return SMOKER_SPEED;
        }
        return 1.0D;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "item" : value.toLowerCase(Locale.ROOT);
    }
}
