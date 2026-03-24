package dev.aicompanion.mod.gather;

import net.minecraft.item.ItemStack;

final class UtilityRepairAdvisor {
    static final double REPAIR_THRESHOLD = 0.2D;
    static final double REPAIR_WORTHINESS_THRESHOLD = 0.6D;

    boolean shouldRepair(ItemStack item) {
        if (item == null || item.isEmpty() || !item.isDamageable()) {
            return false;
        }
        int maxDamage = Math.max(1, item.getMaxDamage());
        double durabilityLeft = (double) (maxDamage - item.getDamage()) / (double) maxDamage;
        return durabilityLeft <= REPAIR_THRESHOLD;
    }

    String emitCode(String itemId, boolean shouldRepair) {
        String normalizedItem = itemId == null || itemId.isBlank() ? "tool" : itemId.toLowerCase(java.util.Locale.ROOT);
        return "utility:repair:item=" + normalizedItem + ":action=" + (shouldRepair ? "repair" : "keep");
    }

    String emitCode(String itemId, boolean shouldRepair, String context, int failureCount) {
        String normalizedItem = itemId == null || itemId.isBlank() ? "tool" : itemId.toLowerCase(java.util.Locale.ROOT);
        String normalizedContext = context == null || context.isBlank() ? "utility" : context.toLowerCase(java.util.Locale.ROOT);
        return "utility:repair:item=" + normalizedItem
            + ":action=" + (shouldRepair ? "repair" : "keep")
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + repairMode(shouldRepair, normalizedContext)
            + ":focus=" + repairFocus(normalizedContext);
    }

    String analyzeRepairVsReplace(String toolType, int durability, int repairCost, int replaceCost) {
        double durabilityRatio = Math.max(0, durability) / 100.0D;
        double repairWorth = replaceCost <= 0 ? 1.0D : (durabilityRatio / Math.max(1, repairCost)) * Math.max(1, replaceCost);
        String action = repairWorth >= REPAIR_WORTHINESS_THRESHOLD ? "repair" : "replace";
        return "utility:repair_economy:item="
            + (toolType == null || toolType.isBlank() ? "tool" : toolType.toLowerCase(java.util.Locale.ROOT))
            + ":score="
            + String.format(java.util.Locale.ROOT, "%.2f", repairWorth)
            + ":action="
            + action;
    }

    private String repairMode(boolean shouldRepair, String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return shouldRepair ? "repair" : "monitor";
    }

    private String repairFocus(String context) {
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "supply";
        }
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        return "maintenance";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }
}
