package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

final class AnimalNamingSystem {
    static final int ANIMAL_NAME_MAX_LENGTH = 24;

    private final Map<String, String> namesByAnimalId = new HashMap<>();
    private final Map<String, String> animalIdsByName = new HashMap<>();

    void assignName(String animalId, String name) {
        if (animalId == null || animalId.isBlank() || name == null || name.isBlank()) {
            return;
        }
        String normalizedId = animalId.toLowerCase(java.util.Locale.ROOT);
        String normalizedName = name.trim();
        if (normalizedName.length() > ANIMAL_NAME_MAX_LENGTH) {
            normalizedName = normalizedName.substring(0, ANIMAL_NAME_MAX_LENGTH);
        }
        namesByAnimalId.put(normalizedId, normalizedName);
        animalIdsByName.put(normalizedName.toLowerCase(java.util.Locale.ROOT), normalizedId);
    }

    Optional<String> getAnimalByName(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(animalIdsByName.get(name.toLowerCase(java.util.Locale.ROOT)));
    }

    String emitCode(String animalId) {
        return "animal:naming:id=" + (animalId == null || animalId.isBlank() ? "animal" : animalId.toLowerCase(java.util.Locale.ROOT));
    }
}
