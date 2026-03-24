package dev.aicompanion.mod.gather;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

final class AnimalClassifier {
    enum AnimalRole { BREEDING, FOOD, RESOURCE, PET }

    Set<AnimalRole> classify(String animalType) {
        String normalized = normalize(animalType);
        return switch (normalized) {
            case "cow", "mooshroom" -> Set.of(AnimalRole.BREEDING, AnimalRole.FOOD, AnimalRole.RESOURCE);
            case "sheep" -> Set.of(AnimalRole.BREEDING, AnimalRole.FOOD, AnimalRole.RESOURCE);
            case "chicken" -> Set.of(AnimalRole.BREEDING, AnimalRole.FOOD, AnimalRole.RESOURCE);
            case "pig" -> Set.of(AnimalRole.BREEDING, AnimalRole.FOOD);
            case "horse", "donkey", "mule" -> Set.of(AnimalRole.PET, AnimalRole.RESOURCE);
            case "cat", "wolf" -> Set.of(AnimalRole.PET);
            default -> new LinkedHashSet<>();
        };
    }

    String emitCode(String animalType) {
        Set<AnimalRole> roles = classify(animalType);
        String roleText = roles.isEmpty()
            ? "none"
            : roles.stream().map(role -> role.name().toLowerCase(Locale.ROOT)).sorted().collect(Collectors.joining(","));
        return "animal:class:type=" + normalize(animalType) + ":roles=" + roleText;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "animal" : value.toLowerCase(Locale.ROOT);
    }
}
