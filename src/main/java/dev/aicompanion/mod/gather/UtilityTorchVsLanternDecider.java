package dev.aicompanion.mod.gather;

final class UtilityTorchVsLanternDecider {
    static final int TORCH_LIGHT_LEVEL = 14;

    String decideLightSource(String location, boolean isUnderground, int availableTorches, int availableLanterns) {
        String choice;
        if (isUnderground || availableLanterns <= 0) {
            choice = "torch";
        } else if (availableTorches <= 0) {
            choice = "lantern";
        } else {
            choice = "base".equalsIgnoreCase(location) ? "lantern" : "torch";
        }
        return "utility:light_choice:location="
            + (location == null || location.isBlank() ? "base" : location.toLowerCase(java.util.Locale.ROOT))
            + ":choice="
            + choice
            + ":torch_level="
            + TORCH_LIGHT_LEVEL;
    }
}
