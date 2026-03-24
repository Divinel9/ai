package dev.aicompanion.mod.storage;

import java.util.List;
import java.util.Locale;

public final class CraftingController {
    public static String normalizeCraftTarget(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("곡괭이") || lower.contains("pickaxe")) return "pickaxe";
        if (lower.contains("도끼") || lower.contains("axe")) return "axe";
        if (lower.contains("횃불") || lower.contains("torch")) return "torch";
        if (lower.contains("사다리") || lower.contains("ladder")) return "ladder";
        return "";
    }

    public static String normalizeSmeltTarget(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("철")) return "raw_iron";
        if (lower.contains("금")) return "raw_gold";
        if (lower.contains("연어")) return "salmon";
        return "";
    }

    public static List<String> missingRecipeInputs(String target) {
        return switch (target == null ? "" : target) {
            case "pickaxe" -> List.of("stick 2", "planks/cobblestone/iron 3");
            case "axe" -> List.of("stick 2", "planks/cobblestone/iron 3");
            case "torch" -> List.of("coal 1", "stick 1");
            case "ladder" -> List.of("stick 7");
            default -> List.of();
        };
    }

    public static String summarizeMissingInputs(String target) {
        List<String> missing = missingRecipeInputs(target);
        if (missing.isEmpty()) {
            return "";
        }
        return "재료가 부족해요: " + String.join(", ", missing);
    }

    public static String summarizeAction(String action, String target) {
        String label = target == null ? "" : target.toLowerCase(Locale.ROOT);
        return switch (action == null ? "" : action) {
            case "craft" -> (label.isBlank() ? "아이템" : label) + " 제작을 준비할게요";
            case "smelt" -> (label.isBlank() ? "재료" : label) + " 제련을 준비할게요";
            default -> "";
        };
    }
}
