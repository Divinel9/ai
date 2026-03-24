package dev.aicompanion.mod.gather;

import java.util.Locale;

final class UtilitySmithingPlanner {
    static final String NETHERITE_UPGRADE = "netherite_upgrade";
    static final double SWORD_UPGRADE_PRIORITY = 1.0D;
    static final double CHESTPLATE_PRIORITY = 0.9D;
    static final double PICKAXE_PRIORITY = 0.8D;

    String planUpgrade(String toolType, String currentMaterial, String targetMaterial) {
        return "utility:smithing:tool="
            + normalize(toolType)
            + ":from="
            + normalize(currentMaterial)
            + ":to="
            + normalize(targetMaterial)
            + ":template="
            + NETHERITE_UPGRADE;
    }

    boolean canUpgrade(String currentMaterial, String targetMaterial, boolean hasTemplate) {
        return hasTemplate
            && "diamond".equals(normalize(currentMaterial))
            && "netherite".equals(normalize(targetMaterial));
    }

    int getTemplateCost(String targetMaterial) {
        return "netherite".equals(normalize(targetMaterial)) ? 1 : 0;
    }

    double priority(String toolType) {
        return switch (normalize(toolType)) {
            case "sword" -> SWORD_UPGRADE_PRIORITY;
            case "chestplate" -> CHESTPLATE_PRIORITY;
            case "pickaxe" -> PICKAXE_PRIORITY;
            default -> 0.5D;
        };
    }

    String emitCode(String toolType, boolean canUpgrade, int templateCost) {
        return "utility:smithing:tool=" + normalize(toolType)
            + ":upgrade=" + canUpgrade
            + ":template_cost=" + Math.max(0, templateCost)
            + ":priority=" + String.format(java.util.Locale.ROOT, "%.2f", priority(toolType));
    }

    String emitCode(String toolType, boolean canUpgrade, int templateCost, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:smithing:tool=" + normalize(toolType)
            + ":upgrade=" + canUpgrade
            + ":template_cost=" + Math.max(0, templateCost)
            + ":priority=" + String.format(java.util.Locale.ROOT, "%.2f", priority(toolType))
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + smithingMode(canUpgrade, normalizedContext)
            + ":focus=" + smithingFocus(normalizedContext);
    }

    private String smithingMode(boolean canUpgrade, String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "hold";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return canUpgrade ? "upgrade" : "prepare";
    }

    private String smithingFocus(String context) {
        if (containsAny(context, "repair", "enchant", "smithing")) {
            return "maintenance";
        }
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "resources";
        }
        return "smithing";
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
