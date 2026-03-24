package dev.aicompanion.mod.gather;

final class UtilityTargetBlockManager {
    String emitCode(int signal, String weapon) {
        return "utility:target_block:signal=" + Math.max(0, signal)
            + ":weapon=" + GatherStringSupport.normalize(weapon, "arrow");
    }
}
