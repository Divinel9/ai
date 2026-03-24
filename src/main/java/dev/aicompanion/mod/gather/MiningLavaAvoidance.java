package dev.aicompanion.mod.gather;

public final class MiningLavaAvoidance {
    public LavaPlan plan(boolean lavaRisk, boolean hasWaterBucket, boolean hasSolidBlocks, boolean inNether) {
        String action;
        if (!lavaRisk) {
            action = "clear";
        } else if (inNether && hasSolidBlocks) {
            action = "block_off";
        } else if (hasWaterBucket && !inNether) {
            action = "bucket_cool";
        } else if (hasSolidBlocks) {
            action = "bridge";
        } else {
            action = "backoff";
        }
        String statusCode = "gather:mining:lava:detected=" + lavaRisk
            + ":nether=" + inNether
            + ":action=" + action;
        return new LavaPlan(lavaRisk, inNether, action, statusCode);
    }

    public record LavaPlan(boolean lavaRisk, boolean nether, String action, String statusCode) {
        public LavaPlan {
            action = action == null || action.isBlank() ? "clear" : action;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:lava:detected=false:nether=false:action=clear"
                : statusCode;
        }
    }
}
