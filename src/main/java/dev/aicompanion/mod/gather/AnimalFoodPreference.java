package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class AnimalFoodPreference {
    static final int FOOD_PREFERENCE_CACHE_SIZE = 30;
    static final int FOOD_MAP_SIZE = 15;
    static final double SECONDARY_FOOD_EFFICIENCY = 0.7D;
    static final boolean UNKNOWN_ANIMAL_DEFAULT = false;

    private static final Map<String, List<String>> DEFAULT_FOODS = Map.ofEntries(
        Map.entry("cow", List.of("wheat")),
        Map.entry("sheep", List.of("wheat")),
        Map.entry("pig", List.of("carrot", "potato", "beetroot")),
        Map.entry("chicken", List.of("wheat_seeds", "pumpkin_seeds", "melon_seeds", "beetroot_seeds", "seeds")),
        Map.entry("rabbit", List.of("carrot", "dandelion")),
        Map.entry("horse", List.of("golden_carrot", "golden_apple", "hay_bale")),
        Map.entry("llama", List.of("hay_bale", "wheat")),
        Map.entry("bee", List.of("flower")),
        Map.entry("wolf", List.of("meat")),
        Map.entry("cat", List.of("cod", "salmon"))
    );

    private final Map<String, String> foodByAnimalType = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
            return size() > FOOD_PREFERENCE_CACHE_SIZE;
        }
    };

    void recordPreference(String animalType, String foodItem) {
        if (animalType == null || animalType.isBlank() || foodItem == null || foodItem.isBlank()) {
            return;
        }
        foodByAnimalType.put(normalize(animalType), normalize(foodItem));
    }

    String getPreferredFood(String animalType) {
        String normalizedAnimal = normalize(animalType);
        if (foodByAnimalType.containsKey(normalizedAnimal)) {
            return foodByAnimalType.get(normalizedAnimal);
        }
        return DEFAULT_FOODS.getOrDefault(normalizedAnimal, List.of("feed")).getFirst();
    }

    List<String> getFoods(String animalType) {
        String normalizedAnimal = normalize(animalType);
        String preferred = foodByAnimalType.get(normalizedAnimal);
        if (preferred != null && !preferred.isBlank()) {
            return List.of(preferred);
        }
        return DEFAULT_FOODS.getOrDefault(normalizedAnimal, List.of("feed"));
    }

    boolean accepts(String animalType, String foodItem) {
        if (foodItem == null || foodItem.isBlank()) {
            return false;
        }
        String normalizedFood = normalize(foodItem);
        return getFoods(animalType).stream().map(this::normalize).anyMatch(normalizedFood::equals);
    }

    double preferenceScore(String animalType, String foodItem) {
        if (!accepts(animalType, foodItem)) {
            return UNKNOWN_ANIMAL_DEFAULT ? 0.1D : 0.0D;
        }
        String normalizedFood = normalize(foodItem);
        List<String> foods = getFoods(animalType);
        if (!foods.isEmpty() && normalizedFood.equals(normalize(foods.getFirst()))) {
            return 1.0D;
        }
        return SECONDARY_FOOD_EFFICIENCY;
    }

    Set<String> supportedAnimals() {
        return DEFAULT_FOODS.keySet();
    }

    String emitCode(String animalType) {
        return "animal:food_preference:type=" + normalize(animalType)
            + ":food=" + getPreferredFood(animalType)
            + ":options=" + Math.min(FOOD_MAP_SIZE, getFoods(animalType).size());
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "animal" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
