package dev.aicompanion.mod.gather;

public final class MiningXpTracker {
    public XpPlan plan(int nearbyOrbs, int bottleCount, int ownerLevel, boolean inventoryPressured) {
        String action;
        if (nearbyOrbs > 0 && !inventoryPressured) {
            action = "collect";
        } else if (nearbyOrbs > 0) {
            action = "collect_then_return";
        } else if (bottleCount > 0) {
            action = "reserve_bottles";
        } else {
            action = "idle";
        }
        String statusCode = "gather:mining:xp:orbs=" + Math.max(0, nearbyOrbs)
            + ":bottles=" + Math.max(0, bottleCount)
            + ":owner_level=" + Math.max(0, ownerLevel)
            + ":action=" + action;
        return new XpPlan(Math.max(0, nearbyOrbs), Math.max(0, bottleCount), Math.max(0, ownerLevel), action, statusCode);
    }

    public record XpPlan(int nearbyOrbs, int bottleCount, int ownerLevel, String action, String statusCode) {
        public XpPlan {
            nearbyOrbs = Math.max(0, nearbyOrbs);
            bottleCount = Math.max(0, bottleCount);
            ownerLevel = Math.max(0, ownerLevel);
            action = action == null || action.isBlank() ? "idle" : action;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:xp:orbs=0:bottles=0:owner_level=0:action=idle"
                : statusCode;
        }
    }
}
