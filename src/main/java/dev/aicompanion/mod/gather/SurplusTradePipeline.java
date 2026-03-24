package dev.aicompanion.mod.gather;

final class SurplusTradePipeline {
    String stage(boolean hasSurplus, boolean tradeReady) {
        if (!hasSurplus) {
            return "idle";
        }
        return tradeReady ? "trade" : "surplus";
    }

    String emitCode(String cropType, String stage) {
        return "farm:pipeline:surplus_trade:crop=" + normalize(cropType) + ":stage=" + normalize(stage);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "idle" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
