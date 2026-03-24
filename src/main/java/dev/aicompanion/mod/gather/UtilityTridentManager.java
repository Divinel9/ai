package dev.aicompanion.mod.gather;

import java.util.List;

final class UtilityTridentManager {
    static final int TRIDENT_MAX_DURABILITY = 250;

    String evaluateTrident(int durability, List<String> enchantments) {
        List<String> safeEnchantments = enchantments == null ? List.of() : enchantments.stream().map(this::normalize).toList();
        String first = safeEnchantments.isEmpty() ? "none" : safeEnchantments.getFirst();
        return "utility:trident:durability=" + Math.max(0, durability) + ":max=" + TRIDENT_MAX_DURABILITY + ":enchant=" + first;
    }

    String planEnchantment(String desiredEnchant) {
        return "utility:trident_plan:enchant=" + normalize(desiredEnchant);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "none" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
