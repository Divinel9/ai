package dev.aicompanion.mod.gather;

public final class MiningFortuneOptimizer {
    public FortunePlan plan(String query, int oreMatches, int exposedMatches) {
        String resource = normalize(query);
        boolean prefer = switch (resource) {
            case "diamond", "coal", "redstone", "lapis", "emerald", "quartz", "copper" -> true;
            default -> false;
        };
        String yieldBand = oreMatches + exposedMatches >= 4 ? "high" : oreMatches > 0 ? "medium" : "low";
        String statusCode = "gather:mining:fortune:resource=" + resource
            + ":prefer=" + prefer
            + ":yield=" + yieldBand;
        return new FortunePlan(resource, prefer, yieldBand, statusCode);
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

    public record FortunePlan(String resource, boolean prefer, String yieldBand, String statusCode) {
        public FortunePlan {
            resource = resource == null || resource.isBlank() ? "coal" : resource;
            yieldBand = yieldBand == null || yieldBand.isBlank() ? "low" : yieldBand;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:fortune:resource=coal:prefer=false:yield=low"
                : statusCode;
        }
    }
}
