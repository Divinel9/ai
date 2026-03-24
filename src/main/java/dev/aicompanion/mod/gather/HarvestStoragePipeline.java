package dev.aicompanion.mod.gather;

final class HarvestStoragePipeline {
    String stage(boolean harvested, boolean sorted, boolean stored) {
        if (!harvested) {
            return "idle";
        }
        if (!sorted) {
            return "sort";
        }
        if (!stored) {
            return "store";
        }
        return "complete";
    }

    String emitCode(String stage) {
        return "farm:pipeline:harvest_store:stage=" + normalize(stage);
    }

    private String normalize(String stage) {
        return stage == null || stage.isBlank() ? "idle" : stage.toLowerCase(java.util.Locale.ROOT);
    }
}
