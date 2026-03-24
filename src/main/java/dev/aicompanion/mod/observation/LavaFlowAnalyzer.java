package dev.aicompanion.mod.observation;

import java.util.List;

public record LavaFlowAnalyzer(String flowState, int sourceBlocks, int movingBlocks, int heatRisk) {
    public static LavaFlowAnalyzer analyze(List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int lava = ObservationRound2Support.countMatches(safeBlocks, "lava");
        int magma = ObservationRound2Support.countMatches(safeBlocks, "magma");
        int risk = Math.max(0, Math.min(100, lava * 15 + magma * 8));
        String state = risk >= 70 ? "eruptive" : (risk >= 35 ? "active" : "stable");
        return new LavaFlowAnalyzer(state, lava, magma, risk);
    }

    public String statusCode() {
        return "observation:lava_flow:state=" + this.flowState + ":sources=" + this.sourceBlocks + ":moving=" + this.movingBlocks + ":risk=" + this.heatRisk;
    }

    public String summary() {
        return "state=" + this.flowState + ",risk=" + this.heatRisk;
    }
}
