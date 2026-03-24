package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;

final class TradeCrossDimensionPlanner {
    static final String DIMENSION_NETHER = "the_nether";

    record CrossDimensionPlan(String dimension, String focusItem, int itemCount) {}

    CrossDimensionPlan planCrossDimensionTrade(String dimension, List<String> tradableItems) {
        List<String> safeItems = tradableItems == null ? List.of() : tradableItems;
        String normalizedDimension = normalize(dimension);
        String focusItem = safeItems.isEmpty() ? "none" : normalize(safeItems.getFirst());
        return new CrossDimensionPlan(normalizedDimension, focusItem, safeItems.size());
    }

    String emitCode(CrossDimensionPlan plan) {
        CrossDimensionPlan safePlan = plan == null ? new CrossDimensionPlan("overworld", "none", 0) : plan;
        return "trade:cross_dimension:dimension="
            + safePlan.dimension()
            + ":focus="
            + safePlan.focusItem()
            + ":count="
            + safePlan.itemCount();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "overworld" : value.toLowerCase(Locale.ROOT);
    }
}
