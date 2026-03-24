package dev.aicompanion.mod.gather;

final class UtilityBedManager {
    String emitCode(String color, int beds, boolean safe) {
        return "utility:bed:color=" + GatherStringSupport.normalize(color, "red")
            + ":beds=" + Math.max(0, beds)
            + ":safe=" + safe;
    }
}
