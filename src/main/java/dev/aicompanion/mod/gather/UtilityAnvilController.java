package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilityAnvilController {
    static final int ANVIL_MAX_COST = 39;
    static final double REPAIR_URGENCY_THRESHOLD = 0.35D;
    static final int COMBINE_ORDER_BONUS = 4;

    boolean canRepair(String itemType, int durability, int maxDurability) {
        return !normalize(itemType).equals("tool")
            && Math.max(0, durability) < Math.max(0, maxDurability);
    }

    int getRepairCost(String itemType, int damage) {
        int materialCost = normalize(itemType).contains("netherite") ? 8 : normalize(itemType).contains("diamond") ? 6 : 2;
        return Math.min(ANVIL_MAX_COST, Math.max(1, Math.max(0, damage) / 40 + materialCost));
    }

    boolean shouldRepair(int durability, int maxDurability, int repairCost) {
        if (maxDurability <= 0) {
            return false;
        }
        double ratio = (double) Math.max(0, durability) / (double) maxDurability;
        return ratio <= REPAIR_URGENCY_THRESHOLD && repairCost <= ANVIL_MAX_COST;
    }

    String emitCode(String item, int cost, boolean worth) {
        return "utility:anvil:item=" + normalize(item)
            + ":cost=" + Math.max(0, cost)
            + ":worth=" + worth;
    }

    String emitCode(String item, int cost, boolean worth, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:anvil:item=" + normalize(item)
            + ":cost=" + Math.max(0, cost)
            + ":worth=" + worth
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + anvilMode(worth, normalizedContext)
            + ":focus=" + anvilFocus(normalizedContext);
    }

    int calculateRepairCost(String itemType, int durabilityLost, int repairCount) {
        int base = Math.max(0, durabilityLost / 50);
        int combinePenalty = Math.max(0, repairCount) * 2;
        if (normalize(itemType).contains("enchanted")) {
            combinePenalty += COMBINE_ORDER_BONUS;
        }
        return Math.min(ANVIL_MAX_COST, base + combinePenalty);
    }

    String emitCode(String itemId, int cost) {
        return "utility:anvil:repaired=" + normalize(itemId) + ":cost=" + Math.max(0, cost);
    }

    private String anvilMode(boolean worth, String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "hold";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return worth ? "repair" : "skip";
    }

    private String anvilFocus(String context) {
        if (containsAny(context, "repair", "enchant")) {
            return "maintenance";
        }
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "resources";
        }
        return "anvil";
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

    private String normalize(String value) {
        return value == null || value.isBlank() ? "tool" : value.toLowerCase(Locale.ROOT);
    }
}
