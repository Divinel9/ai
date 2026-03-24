package dev.aicompanion.mod.entity;

import java.util.Locale;

public final class CompanionToolSelector {
    private CompanionToolSelector() {}

    public static String selectTool(String situation) {
        if (situation == null) return "hand";
        return switch (situation.toLowerCase(Locale.ROOT)) {
            case "mining", "dig" -> "pickaxe";
            case "combat", "fight" -> "sword";
            case "woodcutting", "chop" -> "axe";
            case "farming", "till" -> "hoe";
            case "digging", "excavate" -> "shovel";
            default -> "hand";
        };
    }

    public static boolean isTool(String name) {
        if (name == null) return false;
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.contains("pickaxe") || lower.contains("sword")
            || lower.contains("axe") || lower.contains("hoe") || lower.contains("shovel");
    }

    public static boolean matchesSituation(String tool, String situation) {
        return selectTool(situation).equals(tool);
    }
}
