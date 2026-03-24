package dev.aicompanion.mod.observation.report;

import java.util.List;

public record SummaryReport(String headline, int sections, String highlights, String overall) {
    public static SummaryReport compile(String headline, List<String> highlights, String overall) {
        String safeHighlights = ObservationReportSupport.join(highlights, 3);
        return new SummaryReport(
            ObservationReportSupport.normalize(headline),
            highlights == null ? 0 : highlights.size(),
            safeHighlights.isBlank() ? "none" : safeHighlights,
            ObservationReportSupport.normalize(overall)
        );
    }

    public String statusCode() {
        return "observation:report:summary:headline=" + this.headline + ":sections=" + this.sections + ":highlights=" + this.highlights + ":overall=" + this.overall;
    }

    public String summary() {
        return "headline=" + this.headline + ",sections=" + this.sections + ",overall=" + this.overall;
    }
}
