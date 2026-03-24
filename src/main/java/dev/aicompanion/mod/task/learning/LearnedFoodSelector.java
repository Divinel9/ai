package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.Map;

public final class LearnedFoodSelector {
    private final Map<String, Integer> saturationByFood = new HashMap<>();

    public String selectFood(boolean urgentHealing) {
        if (!this.saturationByFood.isEmpty()) {
            String bestFood = getBestFood();
            if (!bestFood.isBlank()) {
                return urgentHealing ? bestFood : "bread".equals(bestFood) ? bestFood : "bread";
            }
        }
        return urgentHealing ? "cooked_beef" : "bread";
    }

    public void recordFood(String foodType, int saturation) {
        if (foodType == null || foodType.isBlank()) {
            return;
        }
        this.saturationByFood.put(foodType, Math.max(0, saturation));
    }

    public String getBestFood() {
        return this.saturationByFood.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("");
    }

    public boolean shouldEat(String food, int hunger) {
        if (food == null || food.isBlank()) {
            return false;
        }
        if (hunger >= 18) {
            return false;
        }
        int saturation = this.saturationByFood.getOrDefault(food, 0);
        return hunger <= 8 || saturation >= 6;
    }
}
