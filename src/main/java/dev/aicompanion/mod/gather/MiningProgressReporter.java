package dev.aicompanion.mod.gather;

public final class MiningProgressReporter {
    public ProgressPlan report(String query, float miningProgress, int oreMatches, String dangerLevel) {
        String resource = query == null || query.isBlank() ? "coal" : query.toLowerCase(java.util.Locale.ROOT);
        int percent = Math.max(0, Math.min(100, Math.round(Math.max(0.0F, miningProgress) * 100.0F)));
        String pace = oreMatches > 0 ? "locked" : percent >= 50 ? "breaking" : "approaching";
        String statusCode = "gather:mining:progress:resource=" + resource
            + ":percent=" + percent
            + ":pace=" + pace
            + ":danger=" + (dangerLevel == null || dangerLevel.isBlank() ? "low" : dangerLevel);
        return new ProgressPlan(resource, percent, pace, statusCode);
    }

    public record ProgressPlan(String resource, int percent, String pace, String statusCode) {
        public ProgressPlan {
            resource = resource == null || resource.isBlank() ? "coal" : resource;
            percent = Math.max(0, Math.min(100, percent));
            pace = pace == null || pace.isBlank() ? "approaching" : pace;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:progress:resource=coal:percent=0:pace=approaching:danger=low"
                : statusCode;
        }
    }
}
