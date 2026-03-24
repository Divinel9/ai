package dev.aicompanion.mod.observation;

import java.util.List;

public record CaveSystemMapper(int caveSegments, int depthScore, int branchCount, int floodedSegments) {
    public static CaveSystemMapper map(List<Integer> depthSamples, int branchCount, int floodedSegments) {
        List<Integer> safeSamples = depthSamples == null ? List.of() : List.copyOf(depthSamples);
        int depthScore = ObservationRound2Support.relief(safeSamples);
        return new CaveSystemMapper(safeSamples.size(), depthScore, Math.max(0, branchCount), Math.max(0, floodedSegments));
    }

    public String statusCode() {
        return "observation:cave_system:segments=" + this.caveSegments + ":depth_score=" + this.depthScore + ":branches=" + this.branchCount + ":flooded=" + this.floodedSegments;
    }

    public String summary() {
        return "segments=" + this.caveSegments + ",depth=" + this.depthScore + ",branches=" + this.branchCount;
    }
}
