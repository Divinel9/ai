package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

final class SurvivalFoodManagerTest {

    static final class FoodItem {
        final String name;
        final int hungerRestored;
        final float saturation;

        FoodItem(String name, int hungerRestored, float saturation) {
            this.name = name;
            this.hungerRestored = hungerRestored;
            this.saturation = saturation;
        }

        float priority() { return hungerRestored * saturation; }
    }

    static final class SurvivalFoodManager {
        private final Map<String, FoodItem> foods = new HashMap<>();
        private int currentHunger = 20;

        void registerFood(FoodItem food) {
            foods.put(food.name, food);
        }

        Optional<FoodItem> bestFood() {
            return foods.values().stream()
                .max(Comparator.comparingDouble(FoodItem::priority));
        }

        boolean isLowHunger() { return currentHunger <= 6; }

        boolean shouldShareFood(int ownerHunger) {
            return ownerHunger <= 8 && foods.size() >= 2;
        }

        void setHunger(int hunger) { this.currentHunger = hunger; }

        List<String> availableFoods() {
            return foods.keySet().stream().sorted().toList();
        }
    }

    @Test
    void detectsBestFoodByPriority() {
        SurvivalFoodManager manager = new SurvivalFoodManager();
        manager.registerFood(new FoodItem("bread", 5, 0.6F));
        manager.registerFood(new FoodItem("steak", 8, 0.8F));
        manager.registerFood(new FoodItem("apple", 4, 0.3F));

        assertEquals("steak", manager.bestFood().orElseThrow().name);
    }

    @Test
    void lowHungerWarning() {
        SurvivalFoodManager manager = new SurvivalFoodManager();
        manager.setHunger(20);
        assertFalse(manager.isLowHunger());

        manager.setHunger(5);
        assertTrue(manager.isLowHunger());
    }

    @Test
    void sharingLogicRequiresSufficientSupply() {
        SurvivalFoodManager manager = new SurvivalFoodManager();
        manager.registerFood(new FoodItem("bread", 5, 0.6F));

        assertFalse(manager.shouldShareFood(6));

        manager.registerFood(new FoodItem("apple", 4, 0.3F));
        assertTrue(manager.shouldShareFood(6));
        assertFalse(manager.shouldShareFood(15));
    }
}
