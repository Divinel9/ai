package dev.aicompanion.mod.gather;

public final class MiningStripMineController {
    public StripPlan plan(String query, int currentY, int targetY, int oreMatches) {
        String resource = normalize(query);
        int spacing = "diamond".equals(resource) || "redstone".equals(resource) || "netherite".equals(resource) ? 2 : 3;
        int lanes = Math.max(1, oreMatches > 0 ? 2 : 1);
        String heading = targetY < currentY ? "deeper" : targetY > currentY ? "climb" : "steady";
        String statusCode = "gather:mining:strip:resource=" + resource
            + ":spacing=" + spacing
            + ":lanes=" + lanes
            + ":heading=" + heading;
        return new StripPlan(resource, spacing, lanes, heading, statusCode);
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

    public record StripPlan(String resource, int spacing, int lanes, String heading, String statusCode) {
        public StripPlan {
            resource = resource == null || resource.isBlank() ? "coal" : resource;
            spacing = Math.max(1, spacing);
            lanes = Math.max(1, lanes);
            heading = heading == null || heading.isBlank() ? "steady" : heading;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:strip:resource=coal:spacing=3:lanes=1:heading=steady"
                : statusCode;
        }
    }
}
