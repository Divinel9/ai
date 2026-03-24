package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Locale;

final class AutoCookingController {
    record CookingRecipe(String input, int inputCount, String output, String method) {}

    List<CookingRecipe> planCooking(Map<String, Integer> inventory) {
        if (inventory == null || inventory.isEmpty()) {
            return List.of();
        }
        List<CookingRecipe> recipes = new ArrayList<>();
        int wheat = inventory.getOrDefault("wheat", 0);
        if (wheat >= 3) {
            recipes.add(new CookingRecipe("wheat", 3, "bread", "craft"));
        }
        addSmeltRecipe(recipes, inventory, "raw_beef", "cooked_beef");
        addSmeltRecipe(recipes, inventory, "raw_porkchop", "cooked_porkchop");
        addSmeltRecipe(recipes, inventory, "raw_chicken", "cooked_chicken");
        return recipes;
    }

    boolean canCook(String recipe, Map<String, Integer> inventory) {
        if (recipe == null || inventory == null) {
            return false;
        }
        return switch (recipe.toLowerCase(Locale.ROOT)) {
            case "bread" -> inventory.getOrDefault("wheat", 0) >= 3;
            case "cooked_beef" -> inventory.getOrDefault("raw_beef", 0) > 0;
            case "cooked_porkchop" -> inventory.getOrDefault("raw_porkchop", 0) > 0;
            case "cooked_chicken" -> inventory.getOrDefault("raw_chicken", 0) > 0;
            default -> false;
        };
    }

    String emitCode(CookingRecipe recipe) {
        if (recipe == null) {
            return "food:cooking:none";
        }
        return "food:cooking:input=" + recipe.input()
            + ":output=" + recipe.output()
            + ":method=" + recipe.method();
    }

    private void addSmeltRecipe(List<CookingRecipe> recipes, Map<String, Integer> inventory, String input, String output) {
        int count = inventory.getOrDefault(input, 0);
        if (count > 0) {
            recipes.add(new CookingRecipe(input, count, output, "smelt"));
        }
    }
}
