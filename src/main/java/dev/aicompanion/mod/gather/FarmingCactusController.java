package dev.aicompanion.mod.gather;

final class FarmingCactusController {
    String emitCode(int stacks, int sand, boolean safeSpacing) {
        return "farm:cactus:stacks=" + Math.max(0, stacks)
            + ":sand=" + Math.max(0, sand)
            + ":spacing=" + safeSpacing;
    }
}
