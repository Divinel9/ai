package dev.aicompanion.mod.gather;

import java.util.List;

final class UtilityBannerDesigner {
    static final int BANNER_MAX_LAYERS = 6;

    String designBanner(List<String> patterns, List<String> colors) {
        List<String> safePatterns = patterns == null ? List.of() : patterns.stream().limit(BANNER_MAX_LAYERS).map(this::normalize).toList();
        List<String> safeColors = colors == null ? List.of() : colors.stream().limit(BANNER_MAX_LAYERS).map(this::normalize).toList();
        String firstPattern = safePatterns.isEmpty() ? "none" : safePatterns.getFirst();
        String firstColor = safeColors.isEmpty() ? "white" : safeColors.getFirst();
        return "utility:banner:layers=" + safePatterns.size() + ":pattern=" + firstPattern + ":color=" + firstColor;
    }

    String emitCode(List<String> patterns, List<String> colors) {
        return designBanner(patterns, colors);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "none" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
