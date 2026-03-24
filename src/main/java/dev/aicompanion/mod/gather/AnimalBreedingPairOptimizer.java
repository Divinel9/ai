package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;

final class AnimalBreedingPairOptimizer {
    static final int MIN_BREEDING_PAIR_DISTANCE = 3;

    record AnimalPair(String first, String second) {}

    List<AnimalPair> findOptimalPairs(List<String> animals, String animalType) {
        if (animals == null || animals.isEmpty()) {
            return List.of();
        }
        String normalizedType = normalize(animalType);
        List<String> filtered = animals.stream()
            .filter(java.util.Objects::nonNull)
            .map(name -> name.toLowerCase(java.util.Locale.ROOT))
            .filter(name -> name.contains(normalizedType))
            .sorted()
            .toList();
        List<AnimalPair> pairs = new ArrayList<>();
        for (int index = 0; index + 1 < filtered.size(); index += 2) {
            pairs.add(new AnimalPair(filtered.get(index), filtered.get(index + 1)));
        }
        return List.copyOf(pairs);
    }

    String emitCode(String animalType, int pairCount) {
        return "animal:breeding_pairs:type=" + normalize(animalType) + ":count=" + Math.max(0, pairCount);
    }

    private String normalize(String animalType) {
        return animalType == null || animalType.isBlank() ? "animal" : animalType.toLowerCase(java.util.Locale.ROOT);
    }
}
