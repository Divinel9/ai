package dev.aicompanion.mod.gather;

import java.util.LinkedHashSet;
import java.util.List;

final class FoodDiversityManager {
    static final int DIVERSITY_TARGET = 3;

    int countFoodTypes(List<String> foodItems) {
        if (foodItems == null || foodItems.isEmpty()) {
            return 0;
        }
        return new LinkedHashSet<>(foodItems).size();
    }

    boolean isDiverse(List<String> foodItems) {
        return countFoodTypes(foodItems) >= DIVERSITY_TARGET;
    }

    List<String> suggestMissing(List<String> current, List<String> allFoodTypes) {
        if (allFoodTypes == null || allFoodTypes.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<String> currentSet = new LinkedHashSet<>(current == null ? List.of() : current);
        return allFoodTypes.stream().filter(type -> !currentSet.contains(type)).toList();
    }
}
