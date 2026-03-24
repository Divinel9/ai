package dev.aicompanion.mod.gather;

import java.util.List;

final class UtilityFireworkCrafter {
    static final int FIREWORK_MAX_FLIGHT = 3;

    String planFirework(int flightDuration, List<String> colors, String shape) {
        List<String> safeColors = colors == null ? List.of() : colors.stream().map(this::normalize).toList();
        String first = safeColors.isEmpty() ? "white" : safeColors.getFirst();
        int flight = Math.max(1, Math.min(FIREWORK_MAX_FLIGHT, flightDuration));
        return "utility:firework:flight=" + flight + ":color=" + first + ":shape=" + normalize(shape);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "burst" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
