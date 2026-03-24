package dev.aicompanion.mod.gather;

public final class MiningWaterHandler {
    public WaterPlan plan(boolean waterRisk, boolean hasBucket, boolean hasSolidBlocks) {
        String action;
        if (!waterRisk) {
            action = "clear";
        } else if (hasBucket) {
            action = "bucket_source";
        } else if (hasSolidBlocks) {
            action = "block_channel";
        } else {
            action = "reroute";
        }
        String statusCode = "gather:mining:water:detected=" + waterRisk
            + ":bucket=" + hasBucket
            + ":blocks=" + hasSolidBlocks
            + ":action=" + action;
        return new WaterPlan(waterRisk, action, statusCode);
    }

    public record WaterPlan(boolean waterRisk, String action, String statusCode) {
        public WaterPlan {
            action = action == null || action.isBlank() ? "clear" : action;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:water:detected=false:bucket=false:blocks=false:action=clear"
                : statusCode;
        }
    }
}
