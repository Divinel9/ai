package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;
import java.util.Map;

final class UtilityBrewingController {
    static final int BREWING_FUEL_PER_BLAZE_POWDER = 20;
    static final int DEFAULT_BREWING_TIME = 400;
    static final int MAX_MANAGED_STANDS = 5;

    record BrewingRecipe(String potionType, String ingredient, int fuel) {}

    BrewingRecipe lookupRecipe(String potionType) {
        String normalized = normalize(potionType);
        return switch (normalized) {
            case "healing" -> new BrewingRecipe(normalized, "glistering_melon_slice", 1);
            case "strength" -> new BrewingRecipe(normalized, "blaze_powder", 1);
            case "fire_resistance" -> new BrewingRecipe(normalized, "magma_cream", 1);
            case "swiftness" -> new BrewingRecipe(normalized, "sugar", 1);
            default -> new BrewingRecipe(normalized, "nether_wart", 1);
        };
    }

    List<String> getAvailableRecipes(List<String> ingredients) {
        List<String> safeIngredients = ingredients == null ? List.of() : ingredients;
        Map<String, String> recipeByIngredient = Map.of(
            "glistering_melon_slice", "healing",
            "blaze_powder", "strength",
            "ghast_tear", "regeneration",
            "magma_cream", "fire_resistance",
            "sugar", "swiftness"
        );
        return safeIngredients.stream()
            .filter(recipeByIngredient::containsKey)
            .map(recipeByIngredient::get)
            .distinct()
            .toList();
    }

    boolean canBrew(String potionType, Map<String, Integer> ingredients) {
        BrewingRecipe recipe = getRecipe(potionType);
        return ingredients != null && ingredients.getOrDefault(recipe.ingredient(), 0) > 0;
    }

    BrewingRecipe getRecipe(String potionType) {
        return lookupRecipe(potionType);
    }

    int getBrewingTime(String potionType) {
        String normalized = normalize(potionType);
        if ("strength".equals(normalized) || "regeneration".equals(normalized)) {
            return 600;
        }
        return DEFAULT_BREWING_TIME;
    }

    int getPotionValue(String potionType) {
        String normalized = normalize(potionType);
        return switch (normalized) {
            case "healing" -> 8;
            case "strength", "regeneration", "fire_resistance" -> 7;
            default -> 4;
        };
    }

    int batchSize(Map<String, Integer> ingredients, String potionType, int bottleCount) {
        BrewingRecipe recipe = getRecipe(potionType);
        int ingredientCount = ingredients == null ? 0 : ingredients.getOrDefault(recipe.ingredient(), 0);
        return Math.max(0, Math.min(Math.max(0, bottleCount), ingredientCount));
    }

    String emitCode(String potion, int time) {
        return "utility:brewing:potion=" + normalize(potion) + ":count=" + Math.max(0, time);
    }

    String emitCode(String potion, int time, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:brewing:potion=" + normalize(potion)
            + ":count=" + Math.max(0, time)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + brewingMode(normalizedContext)
            + ":focus=" + brewingFocus(normalizedContext);
    }

    String emitCountCode(String potionId, int count) {
        return "utility:brewing:potion=" + normalize(potionId) + ":count=" + Math.max(0, count);
    }

    String emitRecipeCode(BrewingRecipe recipe) {
        BrewingRecipe safeRecipe = recipe == null ? new BrewingRecipe("water", "nether_wart", 0) : recipe;
        return "utility:brewing_recipe:potion="
            + safeRecipe.potionType()
            + ":ingredient="
            + safeRecipe.ingredient()
            + ":fuel="
            + safeRecipe.fuel();
    }

    private String brewingMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "hold";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "restock";
        }
        return "brew";
    }

    private String brewingFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "survival";
        }
        if (containsAny(context, "repair", "enchant")) {
            return "maintenance";
        }
        return "brewing";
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
        return value == null || value.isBlank() ? "water" : value.toLowerCase(Locale.ROOT);
    }
}
