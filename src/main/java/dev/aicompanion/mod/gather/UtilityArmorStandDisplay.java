package dev.aicompanion.mod.gather;

import java.util.List;

final class UtilityArmorStandDisplay {
    static final int ARMOR_STAND_SLOTS = 6;

    String planDisplay(List<String> armorSets, int standCount) {
        List<String> safeSets = armorSets == null ? List.of() : armorSets.stream().limit(Math.max(0, standCount)).map(this::normalize).toList();
        String first = safeSets.isEmpty() ? "none" : safeSets.getFirst();
        return "utility:armor_display:stands=" + Math.max(0, standCount) + ":first=" + first + ":slots=" + ARMOR_STAND_SLOTS;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "none" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
