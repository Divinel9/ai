package dev.aicompanion.mod.gather;

final class FarmingGrowthAccelerator {
    record AccelerationPlan(String strategy, int estimatedSpeedupPercent) {}

    AccelerationPlan plan(boolean hasBoneMeal, int darkSpots, int dryBlocks) {
        if (dryBlocks > 0) {
            return new AccelerationPlan("irrigation", 25);
        }
        if (darkSpots > 0) {
            return new AccelerationPlan("lighting", 15);
        }
        if (hasBoneMeal) {
            return new AccelerationPlan("bonemeal", 35);
        }
        return new AccelerationPlan("maintain", 0);
    }

    String emitCode(AccelerationPlan plan) {
        AccelerationPlan normalized = plan == null ? new AccelerationPlan("maintain", 0) : plan;
        return "farm:accelerate:strategy=" + normalize(normalized.strategy())
            + ":estimated_speedup=" + Math.max(0, normalized.estimatedSpeedupPercent());
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "maintain" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
