package dev.aicompanion.mod.gather;

final class UtilityPistonController {
    static final int MAX_PUSHABLE_BLOCKS = 12;

    boolean shouldActivate(boolean hasRedstoneSignal, boolean isExtended) {
        return hasRedstoneSignal != isExtended;
    }

    int getPushableBlocks(int maxPush) {
        return Math.max(0, Math.min(MAX_PUSHABLE_BLOCKS, maxPush));
    }

    int getTimingDelay(int tickDelay) {
        return Math.max(0, tickDelay);
    }

    String emitCode(boolean activated, int pushed) {
        return "utility:piston:activated=" + activated + ":pushed=" + Math.max(0, pushed);
    }

    String emitCode(String mode, int extension) {
        return "utility:piston:mode=" + (mode == null || mode.isBlank() ? "idle" : mode.toLowerCase(java.util.Locale.ROOT))
            + ":extension=" + Math.max(0, extension);
    }
}
