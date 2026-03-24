package dev.aicompanion.mod.gather;

public final class MiningSilkTouchDecider {
    public SilkTouchPlan decide(String query, boolean inventoryPressured, int rareMaterials) {
        String resource = normalize(query);
        boolean prefer = switch (resource) {
            case "stone" -> true;
            case "diamond", "emerald" -> !inventoryPressured && rareMaterials == 0;
            case "redstone", "lapis", "coal", "quartz", "copper", "gold", "iron", "netherite" -> false;
            default -> false;
        };
        String reason = prefer ? "preserve_block" : inventoryPressured ? "inventory_pressure" : "direct_yield";
        String statusCode = "gather:mining:silk_touch:resource=" + resource
            + ":prefer=" + prefer
            + ":reason=" + reason;
        return new SilkTouchPlan(resource, prefer, reason, statusCode);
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

    public record SilkTouchPlan(String resource, boolean prefer, String reason, String statusCode) {
        public SilkTouchPlan {
            resource = resource == null || resource.isBlank() ? "coal" : resource;
            reason = reason == null || reason.isBlank() ? "direct_yield" : reason;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:silk_touch:resource=coal:prefer=false:reason=direct_yield"
                : statusCode;
        }
    }
}
