package dev.aicompanion.mod.gather;

public final class MiningDepthController {
    public static final int DIAMOND_TARGET_Y = -59;
    public static final int NETHERITE_TARGET_Y = 15;

    public DepthPlan plan(String query, boolean inNether) {
        String normalized = query == null ? "" : query.toLowerCase(java.util.Locale.ROOT);
        int targetY;
        String resource;
        if (normalized.contains("netherite") || normalized.contains("ancient_debris")) {
            resource = "netherite";
            targetY = NETHERITE_TARGET_Y;
        } else if (normalized.contains("diamond")) {
            resource = "diamond";
            targetY = DIAMOND_TARGET_Y;
        } else if (normalized.contains("lapis")) {
            resource = "lapis";
            targetY = -1;
        } else if (normalized.contains("redstone")) {
            resource = "redstone";
            targetY = -58;
        } else if (normalized.contains("gold")) {
            resource = inNether ? "nether_gold" : "gold";
            targetY = inNether ? 15 : -16;
        } else if (normalized.contains("copper")) {
            resource = "copper";
            targetY = 48;
        } else if (normalized.contains("iron")) {
            resource = "iron";
            targetY = 16;
        } else if (normalized.contains("emerald")) {
            resource = "emerald";
            targetY = 232;
        } else if (normalized.contains("quartz")) {
            resource = "quartz";
            targetY = 96;
        } else {
            resource = inNether ? "quartz" : "coal";
            targetY = inNether ? 64 : 96;
        }
        String statusCode = "gather:mining:depth:resource=" + resource + ":target_y=" + targetY + ":nether=" + inNether;
        return new DepthPlan(resource, targetY, inNether, statusCode);
    }

    public record DepthPlan(String resource, int targetY, boolean nether, String statusCode) {
        public DepthPlan {
            resource = resource == null || resource.isBlank() ? "coal" : resource;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:depth:resource=coal:target_y=96:nether=false"
                : statusCode;
        }
    }
}
