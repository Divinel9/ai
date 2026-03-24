package dev.aicompanion.mod.gather;

public final class MiningBranchMineController {
    public BranchPlan plan(String query, int corridorLength, int oreMatches, boolean inventoryPressured) {
        String resource = normalize(query);
        int spacing = "diamond".equals(resource) || "redstone".equals(resource) ? 3 : 4;
        int branchLength = Math.max(4, Math.min(16, corridorLength / 2 + 4));
        int branchCount = Math.max(1, Math.min(6, corridorLength / Math.max(1, spacing)));
        String mode = inventoryPressured ? "short_cycle" : oreMatches > 0 ? "target_lock" : "survey";
        String statusCode = "gather:mining:branch:resource=" + resource
            + ":spacing=" + spacing
            + ":length=" + branchLength
            + ":count=" + branchCount
            + ":mode=" + mode;
        return new BranchPlan(resource, spacing, branchLength, branchCount, mode, statusCode);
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

    public record BranchPlan(String resource, int spacing, int branchLength, int branchCount, String mode, String statusCode) {
        public BranchPlan {
            resource = resource == null || resource.isBlank() ? "coal" : resource;
            spacing = Math.max(1, spacing);
            branchLength = Math.max(1, branchLength);
            branchCount = Math.max(1, branchCount);
            mode = mode == null || mode.isBlank() ? "survey" : mode;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:branch:resource=coal:spacing=4:length=4:count=1:mode=survey"
                : statusCode;
        }
    }
}
