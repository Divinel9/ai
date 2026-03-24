package dev.aicompanion.mod.gather;

final class FarmCreationPlantPipeline {
    String stage(boolean hasFarmland, boolean hasSeeds) {
        if (!hasFarmland) {
            return "prepare";
        }
        if (!hasSeeds) {
            return "await_seed";
        }
        return "plant";
    }

    String emitCode(String stage, int retries) {
        return "farm:pipeline:create_plant:stage=" + normalize(stage) + ":retries=" + Math.max(0, retries);
    }

    private String normalize(String stage) {
        return stage == null || stage.isBlank() ? "idle" : stage.toLowerCase(java.util.Locale.ROOT);
    }
}
