package dev.aicompanion.mod.gather;

final class UtilityBrushController {
    String emitCode(String blockType, int dust, boolean suspicious) {
        return "utility:brush:block=" + GatherStringSupport.normalize(blockType, "sand")
            + ":dust=" + Math.max(0, dust)
            + ":suspicious=" + suspicious;
    }
}
