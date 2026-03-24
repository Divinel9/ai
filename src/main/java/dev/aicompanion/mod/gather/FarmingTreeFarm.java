package dev.aicompanion.mod.gather;

final class FarmingTreeFarm {
    String emitCode(String treeType, int saplings, int logs, int spacing) {
        return "farm:tree:type=" + (treeType == null || treeType.isBlank() ? "oak" : treeType.toLowerCase(java.util.Locale.ROOT))
            + ":saplings=" + Math.max(0, saplings)
            + ":logs=" + Math.max(0, logs)
            + ":spacing=" + Math.max(1, spacing);
    }
}
