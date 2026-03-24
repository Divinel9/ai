package dev.aicompanion.mod.gather;

final class FarmingHoePlanner {
    String emitCode(String hoeItem, int rows, int durability) {
        return "farm:hoe_planner:item=" + GatherStringSupport.normalize(hoeItem, "hoe")
            + ":rows=" + Math.max(0, rows)
            + ":durability=" + Math.max(0, durability)
            + ":replace=" + (durability < 32);
    }
}
