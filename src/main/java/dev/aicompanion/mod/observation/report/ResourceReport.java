package dev.aicompanion.mod.observation.report;

import java.util.Map;

public record ResourceReport(String dominantResource, int totalNodes, int averageYield, String scarcity) {
    public static ResourceReport compile(Map<String, Integer> resourceCounts) {
        int total = ObservationReportSupport.sum(resourceCounts);
        int average = ObservationReportSupport.average(resourceCounts);
        String scarcity = total >= 20 ? "abundant" : (total >= 8 ? "steady" : "scarce");
        return new ResourceReport(ObservationReportSupport.dominant(resourceCounts), total, average, scarcity);
    }

    public String statusCode() {
        return "observation:report:resource:dominant=" + this.dominantResource + ":total=" + this.totalNodes + ":average=" + this.averageYield + ":scarcity=" + this.scarcity;
    }

    public String summary() {
        return "dominant=" + this.dominantResource + ",total=" + this.totalNodes + ",scarcity=" + this.scarcity;
    }
}
