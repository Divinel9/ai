package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class FarmingAutoSeedRetriever {
    static final int SEED_RETRIEVAL_BATCH_SIZE = 32;

    record SeedRetrievalPlan(String cropType, int needed, int retrieved, int batches, BlockPos chestPos) {}

    SeedRetrievalPlan retrieveSeedsFromStorage(String cropType, int needed, BlockPos chestPos) {
        int normalizedNeeded = Math.max(0, needed);
        int retrieved = Math.min(normalizedNeeded, SEED_RETRIEVAL_BATCH_SIZE);
        int batches = retrieved == 0 ? 0 : (int) Math.ceil((double) normalizedNeeded / SEED_RETRIEVAL_BATCH_SIZE);
        return new SeedRetrievalPlan(normalize(cropType), normalizedNeeded, retrieved, batches, chestPos == null ? BlockPos.ORIGIN : chestPos.toImmutable());
    }

    String emitCode(SeedRetrievalPlan plan) {
        SeedRetrievalPlan normalized = plan == null
            ? new SeedRetrievalPlan("seed", 0, 0, 0, BlockPos.ORIGIN)
            : plan;
        return "farm:seed_retrieval:crop=" + normalized.cropType()
            + ":needed=" + normalized.needed()
            + ":retrieved=" + normalized.retrieved()
            + ":batches=" + normalized.batches();
    }

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "seed" : cropType.toLowerCase(java.util.Locale.ROOT);
    }
}
