package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class AnimalProductStorage {
    static final int STORAGE_PIPELINE_MAX_DISTANCE = 32;
    private final java.util.Map<String, Integer> stockByProduct = new java.util.LinkedHashMap<>();

    record StoragePipeline(String productType, BlockPos penPos, BlockPos chestPos, int distance, boolean direct) {}

    StoragePipeline buildStoragePipeline(String productType, BlockPos penPos, BlockPos chestPos) {
        BlockPos source = penPos == null ? BlockPos.ORIGIN : penPos.toImmutable();
        BlockPos target = chestPos == null ? BlockPos.ORIGIN : chestPos.toImmutable();
        int distance = Math.abs(source.getX() - target.getX())
            + Math.abs(source.getY() - target.getY())
            + Math.abs(source.getZ() - target.getZ());
        return new StoragePipeline(
            normalize(productType),
            source,
            target,
            Math.min(STORAGE_PIPELINE_MAX_DISTANCE, distance),
            distance <= STORAGE_PIPELINE_MAX_DISTANCE
        );
    }

    String emitPipelineCode(StoragePipeline pipeline) {
        StoragePipeline safePipeline = pipeline == null
            ? new StoragePipeline("product", BlockPos.ORIGIN, BlockPos.ORIGIN, 0, true)
            : pipeline;
        return "animal:storage_pipeline:product=" + safePipeline.productType()
            + ":from=" + safePipeline.penPos().getX() + "," + safePipeline.penPos().getY() + "," + safePipeline.penPos().getZ()
            + ":to=" + safePipeline.chestPos().getX() + "," + safePipeline.chestPos().getY() + "," + safePipeline.chestPos().getZ()
            + ":distance=" + safePipeline.distance()
            + ":direct=" + safePipeline.direct();
    }

    String emitCode(String product, int count, BlockPos chestPos) {
        BlockPos pos = chestPos == null ? BlockPos.ORIGIN : chestPos;
        return "animal:stored:product=" + normalize(product)
            + ":count=" + Math.max(0, count)
            + ":chest=" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    int recordProduct(String productType, int amount) {
        String key = normalize(productType);
        int updated = Math.max(0, this.stockByProduct.getOrDefault(key, 0) + Math.max(0, amount));
        this.stockByProduct.put(key, updated);
        return updated;
    }

    int getStock(String productType) {
        return this.stockByProduct.getOrDefault(normalize(productType), 0);
    }

    int getTotalProducts() {
        return this.stockByProduct.values().stream().mapToInt(Integer::intValue).sum();
    }

    boolean shouldCollect(String product, int currentStock, int maxStock) {
        String safeProduct = normalize(product);
        int threshold = "milk_bucket".equals(safeProduct) ? Math.max(1, maxStock / 2) : Math.max(1, maxStock - 2);
        return Math.max(0, currentStock) < threshold;
    }

    String emitCode(String product, int collected) {
        return "animal:stored:product=" + normalize(product) + ":count=" + Math.max(0, collected);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "product" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
