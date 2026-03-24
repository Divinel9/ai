package dev.aicompanion.mod.gather;

final class FarmingDripleafController {
    String emitCode(int stems, int platforms, int waterPools) {
        return "farm:dripleaf:stems=" + Math.max(0, stems)
            + ":platforms=" + Math.max(0, platforms)
            + ":pools=" + Math.max(0, waterPools);
    }
}
