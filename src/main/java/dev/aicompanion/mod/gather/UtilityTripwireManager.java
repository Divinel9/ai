package dev.aicompanion.mod.gather;

final class UtilityTripwireManager {
    String emitCode(int hooks, int length, boolean armed) {
        return "utility:tripwire:hooks=" + Math.max(0, hooks)
            + ":length=" + Math.max(0, length)
            + ":armed=" + armed;
    }
}
