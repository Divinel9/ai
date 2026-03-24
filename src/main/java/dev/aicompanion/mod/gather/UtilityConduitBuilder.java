package dev.aicompanion.mod.gather;

final class UtilityConduitBuilder {
    String emitCode(int prismarine, int rings, boolean waterlogged) {
        return "utility:conduit:prismarine=" + Math.max(0, prismarine)
            + ":rings=" + Math.max(0, rings)
            + ":water=" + waterlogged;
    }
}
