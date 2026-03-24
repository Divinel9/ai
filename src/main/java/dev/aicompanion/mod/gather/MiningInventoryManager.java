package dev.aicompanion.mod.gather;

public final class MiningInventoryManager {
    public InventoryPlan plan(int freeSlots, int cobbleCount, int dirtCount, int gravelCount, int rareMaterials, boolean pressured) {
        int junkLoad = Math.max(0, cobbleCount) + Math.max(0, dirtCount) + Math.max(0, gravelCount);
        String action;
        if (pressured && junkLoad >= 96) {
            action = "discard_low_value";
        } else if (pressured) {
            action = "return_or_store";
        } else if (rareMaterials > 0) {
            action = "protect_rare";
        } else {
            action = "keep_mining";
        }
        String statusCode = "gather:mining:inventory:free=" + Math.max(0, freeSlots)
            + ":junk=" + junkLoad
            + ":rare=" + Math.max(0, rareMaterials)
            + ":action=" + action;
        return new InventoryPlan(Math.max(0, freeSlots), junkLoad, Math.max(0, rareMaterials), action, statusCode);
    }

    public record InventoryPlan(int freeSlots, int junkLoad, int rareMaterials, String action, String statusCode) {
        public InventoryPlan {
            freeSlots = Math.max(0, freeSlots);
            junkLoad = Math.max(0, junkLoad);
            rareMaterials = Math.max(0, rareMaterials);
            action = action == null || action.isBlank() ? "keep_mining" : action;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:inventory:free=0:junk=0:rare=0:action=keep_mining"
                : statusCode;
        }
    }
}
