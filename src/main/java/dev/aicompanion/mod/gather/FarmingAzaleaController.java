package dev.aicompanion.mod.gather;

final class FarmingAzaleaController {
    String emitCode(int bushes, int rooted, int boneMeal) {
        return "farm:azalea:bushes=" + Math.max(0, bushes)
            + ":rooted=" + Math.max(0, rooted)
            + ":bone_meal=" + Math.max(0, boneMeal);
    }
}
