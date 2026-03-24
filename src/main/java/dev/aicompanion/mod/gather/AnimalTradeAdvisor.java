package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;

final class AnimalTradeAdvisor {
    static final int BASE_LEATHER_VALUE = 1;

    List<String> getAnimalTradeAdvice(String animalType) {
        String normalized = normalize(animalType);
        return switch (normalized) {
            case "sheep" -> List.of("wool_to_emerald", "carpet_to_trade");
            case "cow" -> List.of("milk_to_food_loop", "leather_to_books");
            case "chicken" -> List.of("egg_stockpile", "feather_arrow_supply");
            case "pig" -> List.of("meat_trade", "breeding_for_food");
            default -> List.of("animal_product_trade");
        };
    }

    int estimateTradeValue(String animalType, String productType, int quantity) {
        String normalizedProduct = normalize(productType);
        int baseValue = switch (normalizedProduct) {
            case "leather" -> BASE_LEATHER_VALUE;
            case "wool" -> 1;
            case "milk_bucket" -> 2;
            case "egg" -> 1;
            case "honey_bottle" -> 3;
            default -> 1;
        };
        int typeBonus = normalize(animalType).equals("cow") && normalizedProduct.equals("leather") ? 1 : 0;
        return Math.max(0, quantity) * (baseValue + typeBonus);
    }

    String emitCode(String animalType) {
        List<String> advice = getAnimalTradeAdvice(animalType);
        String primary = advice.isEmpty() ? "animal_product_trade" : advice.getFirst();
        return "animal:trade_advice:type=" + normalize(animalType) + ":primary=" + primary;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "animal" : value.toLowerCase(Locale.ROOT);
    }
}
