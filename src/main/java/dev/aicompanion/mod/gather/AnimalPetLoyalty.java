package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class AnimalPetLoyalty {
    static final int LOYALTY_MAX = 100;
    private static final int INTERACTION_POINTS = 10;

    private final Map<String, Integer> loyaltyByPet = new HashMap<>();

    int trackLoyalty(String petId, String petType, int interactionCount) {
        String normalizedId = normalizeId(petId);
        int typeBonus = switch (normalizeType(petType)) {
            case "wolf" -> 5;
            case "cat" -> 5;
            default -> 2;
        };
        int updated = Math.min(
            LOYALTY_MAX,
            loyaltyByPet.getOrDefault(normalizedId, 0) + Math.max(0, interactionCount) * INTERACTION_POINTS + typeBonus
        );
        loyaltyByPet.put(normalizedId, updated);
        return updated;
    }

    String getLoyaltyLevel(String petId) {
        int loyalty = loyaltyByPet.getOrDefault(normalizeId(petId), 0);
        if (loyalty >= 80) {
            return "devoted";
        }
        if (loyalty >= 50) {
            return "bonded";
        }
        if (loyalty >= 20) {
            return "warming";
        }
        return "wild";
    }

    String emitCode(String petId, String petType) {
        String normalizedId = normalizeId(petId);
        return "animal:loyalty:id=" + normalizedId
            + ":type=" + normalizeType(petType)
            + ":value=" + loyaltyByPet.getOrDefault(normalizedId, 0)
            + ":level=" + getLoyaltyLevel(petId);
    }

    private String normalizeId(String value) {
        return value == null || value.isBlank() ? "pet" : value.toLowerCase(Locale.ROOT);
    }

    private String normalizeType(String value) {
        return value == null || value.isBlank() ? "pet" : value.toLowerCase(Locale.ROOT);
    }
}
