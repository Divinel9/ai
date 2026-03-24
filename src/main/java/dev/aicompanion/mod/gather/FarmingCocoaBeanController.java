package dev.aicompanion.mod.gather;

final class FarmingCocoaBeanController {
    String emitCode(int jungleLogs, int maturePods, boolean accessible) {
        return "farm:cocoa:jungle_logs=" + Math.max(0, jungleLogs)
            + ":pods=" + Math.max(0, maturePods)
            + ":accessible=" + accessible
            + ":action=" + (maturePods > 0 ? "harvest" : "grow");
    }
}
