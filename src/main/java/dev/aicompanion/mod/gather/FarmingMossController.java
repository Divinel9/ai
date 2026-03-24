package dev.aicompanion.mod.gather;

final class FarmingMossController {
    String emitCode(int blocks, int boneMeal, int spread) {
        return "farm:moss:blocks=" + Math.max(0, blocks)
            + ":bone_meal=" + Math.max(0, boneMeal)
            + ":spread=" + Math.max(0, spread);
    }
}
