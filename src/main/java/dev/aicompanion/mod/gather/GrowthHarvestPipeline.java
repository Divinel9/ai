package dev.aicompanion.mod.gather;

final class GrowthHarvestPipeline {
    String stage(boolean hasGrowingCrop, boolean hasRipeCrop) {
        if (hasRipeCrop) {
            return "harvest";
        }
        if (hasGrowingCrop) {
            return "monitor";
        }
        return "idle";
    }

    String emitCode(String stage, long etaTicks) {
        return "farm:pipeline:growth_harvest:stage=" + normalize(stage) + ":eta=" + Math.max(0L, etaTicks);
    }

    private String normalize(String stage) {
        return stage == null || stage.isBlank() ? "idle" : stage.toLowerCase(java.util.Locale.ROOT);
    }
}
