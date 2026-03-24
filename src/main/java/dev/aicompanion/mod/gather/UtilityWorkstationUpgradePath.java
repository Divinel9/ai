package dev.aicompanion.mod.gather;

import java.util.List;

final class UtilityWorkstationUpgradePath {
    static final int UPGRADE_STAGES = 4;

    String planUpgradePath(String currentStation, List<String> availableMaterials) {
        List<String> safeMaterials = availableMaterials == null ? List.of() : availableMaterials.stream().map(this::normalize).toList();
        String next = safeMaterials.contains("iron_ingot") ? "smithing_table" : "anvil";
        return "utility:upgrade_path:current=" + normalize(currentStation) + ":next=" + next + ":stages=" + UPGRADE_STAGES;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "crafting_table" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
