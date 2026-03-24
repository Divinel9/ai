package dev.aicompanion.mod.gather;

final class FarmingWaterFlowAnalyzer {
    static final int WATER_REACH_RADIUS = 4;

    record FlowReport(int coverage, int efficiency) {}

    FlowReport analyze(int fieldArea, int waterSpots) {
        int normalizedArea = Math.max(1, fieldArea);
        int normalizedWater = Math.max(0, waterSpots);
        int coverage = Math.min(normalizedArea, normalizedWater * 9);
        int efficiency = Math.min(100, (int) Math.round((coverage * 100.0D) / normalizedArea));
        return new FlowReport(coverage, efficiency);
    }

    FlowReport analyzeFlow(int waterSources, int fieldWidth, int fieldDepth) {
        int area = Math.max(1, fieldWidth) * Math.max(1, fieldDepth);
        int coverage = Math.min(area, Math.max(0, waterSources) * ((WATER_REACH_RADIUS * 2 + 1) * (WATER_REACH_RADIUS * 2 + 1)));
        int efficiency = (int) Math.round((coverage * 100.0D) / area);
        return new FlowReport(coverage, Math.max(0, Math.min(100, efficiency)));
    }

    int getDeadZones(int width, int depth, int waterSources) {
        int area = Math.max(1, width) * Math.max(1, depth);
        return Math.max(0, area - analyzeFlow(waterSources, width, depth).coverage());
    }

    int getOptimalWaterCount(int width, int depth) {
        int area = Math.max(1, width) * Math.max(1, depth);
        int perSourceCoverage = (WATER_REACH_RADIUS * 2 + 1) * (WATER_REACH_RADIUS * 2 + 1);
        return Math.max(1, (int) Math.ceil(area / (double) perSourceCoverage));
    }

    String emitCode(FlowReport report) {
        FlowReport normalized = report == null ? new FlowReport(0, 0) : report;
        return "farm:water_flow:coverage=" + Math.max(0, normalized.coverage()) + ":efficiency=" + Math.max(0, normalized.efficiency());
    }

    String emitCode(int sources, int coverage) {
        return "farm:water_flow:sources=" + Math.max(0, sources) + ":coverage=" + Math.max(0, coverage);
    }
}
