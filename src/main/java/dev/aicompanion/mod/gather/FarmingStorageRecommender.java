package dev.aicompanion.mod.gather;

import java.util.Locale;

final class FarmingStorageRecommender {
    static final int STORAGE_THRESHOLD_SELL = 128;
    private static final int STORAGE_THRESHOLD_COMPOST = 16;

    String recommendStorage(String cropType, int quantity) {
        String normalizedCrop = normalize(cropType);
        int normalizedQuantity = Math.max(0, quantity);
        if (normalizedQuantity >= STORAGE_THRESHOLD_SELL) {
            return "trade";
        }
        if ("beetroot".equals(normalizedCrop) && normalizedQuantity <= STORAGE_THRESHOLD_COMPOST) {
            return "compost";
        }
        if ("seeds".equals(normalizedCrop) || normalizedCrop.endsWith("_seeds")) {
            return "seed_bank";
        }
        return "chest";
    }

    String emitCode(String cropType, String mode) {
        return "farm:storage:crop=" + normalize(cropType)
            + ":mode=" + (mode == null || mode.isBlank() ? "chest" : mode.toLowerCase(Locale.ROOT));
    }

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(Locale.ROOT);
    }
}
