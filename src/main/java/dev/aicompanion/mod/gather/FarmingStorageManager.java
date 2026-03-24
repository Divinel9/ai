package dev.aicompanion.mod.gather;

final class FarmingStorageManager {
    record StoragePlan(String cropType, int quantity, String destination) {}

    private final FarmingStorageRecommender farmingStorageRecommender = new FarmingStorageRecommender();

    StoragePlan plan(String cropType, int quantity) {
        return new StoragePlan(cropType == null || cropType.isBlank() ? "crop" : cropType, Math.max(0, quantity), this.farmingStorageRecommender.recommendStorage(cropType, quantity));
    }

    String emitCode(StoragePlan plan) {
        StoragePlan resolved = plan == null ? new StoragePlan("crop", 0, "chest") : plan;
        return "farm:storage_manager:crop=" + resolved.cropType()
            + ":count=" + resolved.quantity()
            + ":destination=" + resolved.destination();
    }
}
