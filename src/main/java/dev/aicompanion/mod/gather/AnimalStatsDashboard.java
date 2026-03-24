package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Map;

final class AnimalStatsDashboard {
    record AnimalStats(int totalAnimals, Map<String, Double> distribution, int totalProducts) {}

    AnimalStats getStats(Map<String, Integer> animals, Map<String, Integer> products) {
        int totalAnimals = animals == null ? 0 : animals.values().stream().mapToInt(Integer::intValue).sum();
        int totalProducts = products == null ? 0 : products.values().stream().mapToInt(Integer::intValue).sum();
        Map<String, Double> distribution = new LinkedHashMap<>();
        if (animals != null && totalAnimals > 0) {
            for (Map.Entry<String, Integer> entry : animals.entrySet()) {
                distribution.put(entry.getKey(), entry.getValue() / (double) totalAnimals);
            }
        }
        return new AnimalStats(totalAnimals, distribution, totalProducts);
    }

    String toStatusCode(AnimalStats stats) {
        return "animal:stats:total=" + stats.totalAnimals() + ":products=" + stats.totalProducts();
    }

    String emitDetailedCode(String animalType, int count, int bred, int produced) {
        return "animal:stats:type=" + (animalType == null || animalType.isBlank() ? "animal" : animalType)
            + ":count=" + Math.max(0, count)
            + ":bred=" + Math.max(0, bred)
            + ":produced=" + Math.max(0, produced);
    }
}
