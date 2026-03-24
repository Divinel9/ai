package dev.aicompanion.mod.gather;

import java.util.Map;

final class FarmingCropDiversityTracker {
    private final FarmingAdvancedPlannerCore plannerCore = new FarmingAdvancedPlannerCore();

    String emitCode(Map<String, Integer> cropCounts) {
        double diversity = this.plannerCore.diversity(cropCounts);
        int total = cropCounts == null ? 0 : cropCounts.values().stream().mapToInt(value -> Math.max(0, value == null ? 0 : value)).sum();
        return "farm:crop_diversity:types=" + (cropCounts == null ? 0 : cropCounts.size())
            + ":total=" + total
            + ":score=" + GatherStringSupport.ratio(diversity);
    }
}
