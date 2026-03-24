package dev.aicompanion.mod.gather;

final class UtilityRepeaterManager {
    String emitCode(int delay, boolean locked) {
        return "utility:repeater:delay=" + Math.max(0, delay)
            + ":locked=" + locked;
    }
}
