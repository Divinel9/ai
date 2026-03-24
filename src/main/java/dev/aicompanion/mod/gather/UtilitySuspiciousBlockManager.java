package dev.aicompanion.mod.gather;

final class UtilitySuspiciousBlockManager {
    String emitCode(String blockType, int brushed, boolean artifact) {
        return "utility:suspicious_block:block=" + GatherStringSupport.normalize(blockType, "sand")
            + ":brushed=" + Math.max(0, brushed)
            + ":artifact=" + artifact;
    }
}
