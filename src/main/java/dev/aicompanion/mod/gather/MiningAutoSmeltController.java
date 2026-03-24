package dev.aicompanion.mod.gather;

public final class MiningAutoSmeltController {
    public AutoSmeltPlan plan(String query, int rawOreCount, int fuelCount, boolean inventoryPressured) {
        String resource = query == null || query.isBlank() ? "coal" : query.toLowerCase(java.util.Locale.ROOT);
        boolean smeltable = resource.contains("iron") || resource.contains("gold") || resource.contains("copper");
        String action;
        if (!smeltable) {
            action = "skip";
        } else if (rawOreCount > 0 && fuelCount > 0 && inventoryPressured) {
            action = "smelt_now";
        } else if (rawOreCount > 0 && fuelCount > 0) {
            action = "queue";
        } else {
            action = "collect_raw";
        }
        String statusCode = "gather:mining:smelt:resource=" + resource
            + ":raw=" + Math.max(0, rawOreCount)
            + ":fuel=" + Math.max(0, fuelCount)
            + ":action=" + action;
        return new AutoSmeltPlan(resource, action, statusCode);
    }

    public record AutoSmeltPlan(String resource, String action, String statusCode) {
        public AutoSmeltPlan {
            resource = resource == null || resource.isBlank() ? "coal" : resource;
            action = action == null || action.isBlank() ? "skip" : action;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:smelt:resource=coal:raw=0:fuel=0:action=skip"
                : statusCode;
        }
    }
}
