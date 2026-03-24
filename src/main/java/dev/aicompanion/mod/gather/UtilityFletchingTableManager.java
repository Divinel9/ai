package dev.aicompanion.mod.gather;

final class UtilityFletchingTableManager {
    String emitCode(String input, int count) {
        return "utility:fletching:input=" + GatherStringSupport.normalize(input, "stick")
            + ":count=" + Math.max(0, count);
    }
}
