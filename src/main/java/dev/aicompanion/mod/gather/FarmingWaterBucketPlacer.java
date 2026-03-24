package dev.aicompanion.mod.gather;

final class FarmingWaterBucketPlacer {
    String emitCode(int buckets, int drySpots) {
        return "farm:bucket_placer:buckets=" + Math.max(0, buckets)
            + ":dry_spots=" + Math.max(0, drySpots)
            + ":action=" + (drySpots > 0 ? "place" : "hold");
    }
}
