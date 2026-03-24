package dev.aicompanion.mod.gather;

public final class MiningResourceEstimator {
    public EstimatePlan estimate(String query, int oreMatches, int exposedMatches, int corridorLength) {
        String resource = normalize(query);
        int reserve = Math.max(0, oreMatches * 3 + exposedMatches * 2 + corridorLength / 8);
        String band = reserve >= 16 ? "high" : reserve >= 8 ? "medium" : "low";
        String statusCode = "gather:mining:estimate:resource=" + resource
            + ":reserve=" + reserve
            + ":band=" + band;
        return new EstimatePlan(resource, reserve, band, statusCode);
    }

    private String normalize(String query) {
        if (query == null || query.isBlank()) {
            return "coal";
        }
        String normalized = query.toLowerCase(java.util.Locale.ROOT);
        if (normalized.contains("ancient_debris")) {
            return "netherite";
        }
        return normalized;
    }

    public record EstimatePlan(String resource, int reserveEstimate, String band, String statusCode) {
        public EstimatePlan {
            resource = resource == null || resource.isBlank() ? "coal" : resource;
            reserveEstimate = Math.max(0, reserveEstimate);
            band = band == null || band.isBlank() ? "low" : band;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:estimate:resource=coal:reserve=0:band=low"
                : statusCode;
        }
    }
}
