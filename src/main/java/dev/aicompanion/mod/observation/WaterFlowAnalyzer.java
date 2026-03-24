package dev.aicompanion.mod.observation;

import java.util.List;

public record WaterFlowAnalyzer(String flowState, int sourceBlocks, int movingBlocks, int hazardLevel) {
    public static WaterFlowAnalyzer analyze(List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int sources = ObservationRound2Support.countMatches(safeBlocks, "water");
        int moving = ObservationRound2Support.countMatches(safeBlocks, "bubble", "kelp", "seagrass");
        int hazard = Math.max(0, Math.min(100, sources * 10 + moving * 5));
        String state = hazard >= 60 ? "rapid" : (hazard >= 25 ? "steady" : "calm");
        return new WaterFlowAnalyzer(state, sources, moving, hazard);
    }

    public String statusCode() {
        return "observation:water_flow:state=" + this.flowState + ":sources=" + this.sourceBlocks + ":moving=" + this.movingBlocks + ":hazard=" + this.hazardLevel;
    }

    public String summary() {
        return "state=" + this.flowState + ",hazard=" + this.hazardLevel;
    }
}
