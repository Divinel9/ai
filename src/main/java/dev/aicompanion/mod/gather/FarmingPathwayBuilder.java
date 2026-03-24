package dev.aicompanion.mod.gather;

final class FarmingPathwayBuilder {
    String emitCode(int pathLength, int width) {
        return "farm:pathway:length=" + Math.max(0, pathLength)
            + ":width=" + Math.max(1, width)
            + ":blocks=" + Math.max(0, pathLength) * Math.max(1, width);
    }
}
