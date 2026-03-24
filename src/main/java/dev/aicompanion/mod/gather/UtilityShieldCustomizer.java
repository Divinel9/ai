package dev.aicompanion.mod.gather;

final class UtilityShieldCustomizer {
    static final int SHIELD_DURABILITY = 336;

    String planShieldDesign(String bannerPattern, String baseColor) {
        return "utility:shield:pattern="
            + normalize(bannerPattern)
            + ":color="
            + normalize(baseColor)
            + ":durability="
            + SHIELD_DURABILITY;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "none" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
