package dev.aicompanion.mod.gather;

final class SeedRestockPipeline {
    String stage(boolean shortage, boolean tradeAvailable) {
        if (!shortage) {
            return "idle";
        }
        return tradeAvailable ? "trade_buy" : "wait";
    }

    String emitCode(String cropType, String stage, int missingSeeds) {
        return "farm:pipeline:seed_restock:crop=" + normalize(cropType)
            + ":stage=" + normalize(stage)
            + ":missing=" + Math.max(0, missingSeeds);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "idle" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
