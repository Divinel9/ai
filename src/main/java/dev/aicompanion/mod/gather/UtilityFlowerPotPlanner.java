package dev.aicompanion.mod.gather;

import java.util.List;

final class UtilityFlowerPotPlanner {
    static final int FLOWER_POT_VARIANTS = 12;

    String planDecoration(List<String> availableFlowers, int potCount) {
        List<String> safeFlowers = availableFlowers == null ? List.of() : availableFlowers.stream().limit(FLOWER_POT_VARIANTS).map(this::normalize).toList();
        String first = safeFlowers.isEmpty() ? "none" : safeFlowers.getFirst();
        return "utility:flower_pot:pots=" + Math.max(0, potCount) + ":flower=" + first;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "none" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
