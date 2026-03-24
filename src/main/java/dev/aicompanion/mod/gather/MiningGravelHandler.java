package dev.aicompanion.mod.gather;

public final class MiningGravelHandler {
    public GravelPlan plan(boolean gravelRisk, boolean hasShovel, boolean hasSupportBlocks) {
        String action;
        if (!gravelRisk) {
            action = "clear";
        } else if (hasSupportBlocks) {
            action = "support_then_clear";
        } else if (hasShovel) {
            action = "fast_clear";
        } else {
            action = "avoid";
        }
        String statusCode = "gather:mining:gravel:detected=" + gravelRisk
            + ":shovel=" + hasShovel
            + ":support=" + hasSupportBlocks
            + ":action=" + action;
        return new GravelPlan(gravelRisk, action, statusCode);
    }

    public record GravelPlan(boolean gravelRisk, String action, String statusCode) {
        public GravelPlan {
            action = action == null || action.isBlank() ? "clear" : action;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:gravel:detected=false:shovel=false:support=false:action=clear"
                : statusCode;
        }
    }
}
