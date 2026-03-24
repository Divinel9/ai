package dev.aicompanion.mod.memory;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class PlayerPreferenceProfile {
    private static final String STORAGE_CATEGORY = "storage";
    private static final String GATHER_CATEGORY = "gather";
    private static final String FARMING_CATEGORY = "farming";
    private static final String EXPLORE_CATEGORY = "explore";

    private String storagePreference;
    private String gatherPreference;
    private String farmingPreference;
    private String explorationPreference;
    private final double storageOwnerBias;
    private final double storageContainerBias;
    private int observedCommands;
    private final Map<String, Map<String, Integer>> preferences = new LinkedHashMap<>();

    public PlayerPreferenceProfile(
        String storagePreference,
        String gatherPreference,
        String farmingPreference,
        String explorationPreference,
        double storageOwnerBias,
        double storageContainerBias,
        int observedCommands
    ) {
        this.storagePreference = safe(storagePreference);
        this.gatherPreference = safe(gatherPreference);
        this.farmingPreference = safe(farmingPreference);
        this.explorationPreference = safe(explorationPreference);
        this.storageOwnerBias = storageOwnerBias;
        this.storageContainerBias = storageContainerBias;
        this.observedCommands = Math.max(0, observedCommands);
        seed(STORAGE_CATEGORY, this.storagePreference);
        seed(GATHER_CATEGORY, this.gatherPreference);
        seed(FARMING_CATEGORY, this.farmingPreference);
        seed(EXPLORE_CATEGORY, this.explorationPreference);
    }

    public String storagePreference() {
        return this.storagePreference;
    }

    public String gatherPreference() {
        return this.gatherPreference;
    }

    public String farmingPreference() {
        return this.farmingPreference;
    }

    public String explorationPreference() {
        return this.explorationPreference;
    }

    public double storageOwnerBias() {
        return this.storageOwnerBias;
    }

    public double storageContainerBias() {
        return this.storageContainerBias;
    }

    public int observedCommands() {
        return this.observedCommands;
    }

    public PlayerPreferenceProfile recordPreference(String category, String value) {
        String normalizedCategory = normalize(category);
        String normalizedValue = normalize(value);
        if (normalizedCategory.isBlank() || normalizedValue.isBlank()) {
            return this;
        }
        this.preferences.computeIfAbsent(normalizedCategory, ignored -> new LinkedHashMap<>()).merge(normalizedValue, 1, Integer::sum);
        this.observedCommands++;
        String top = getPreference(normalizedCategory);
        if (STORAGE_CATEGORY.equals(normalizedCategory)) {
            this.storagePreference = top;
        } else if (GATHER_CATEGORY.equals(normalizedCategory)) {
            this.gatherPreference = top;
        } else if (FARMING_CATEGORY.equals(normalizedCategory)) {
            this.farmingPreference = top;
        } else if (EXPLORE_CATEGORY.equals(normalizedCategory)) {
            this.explorationPreference = top;
        }
        return this;
    }

    public String getPreference(String category) {
        return topPreference(normalize(category)).orElse("");
    }

    public String getTopPreference(String category) {
        return getPreference(category);
    }

    public double getConfidence(String category) {
        String normalizedCategory = normalize(category);
        Map<String, Integer> categoryPreferences = this.preferences.get(normalizedCategory);
        if (categoryPreferences == null || categoryPreferences.isEmpty()) {
            return 0.0D;
        }
        int total = categoryPreferences.values().stream().mapToInt(Integer::intValue).sum();
        int best = categoryPreferences.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        return total <= 0 ? 0.0D : Math.max(0.0D, Math.min(1.0D, best / (double) total));
    }

    private void seed(String category, String value) {
        if (value.isBlank()) {
            return;
        }
        this.preferences.computeIfAbsent(category, ignored -> new LinkedHashMap<>()).put(normalize(value), Math.max(1, this.observedCommands));
    }

    private Optional<String> topPreference(String category) {
        Map<String, Integer> categoryPreferences = this.preferences.get(category);
        if (categoryPreferences == null || categoryPreferences.isEmpty()) {
            return Optional.empty();
        }
        return categoryPreferences.entrySet().stream()
            .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry::getKey))
            .map(Map.Entry::getKey);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof PlayerPreferenceProfile profile)) {
            return false;
        }
        return Double.compare(this.storageOwnerBias, profile.storageOwnerBias) == 0
            && Double.compare(this.storageContainerBias, profile.storageContainerBias) == 0
            && this.observedCommands == profile.observedCommands
            && Objects.equals(this.storagePreference, profile.storagePreference)
            && Objects.equals(this.gatherPreference, profile.gatherPreference)
            && Objects.equals(this.farmingPreference, profile.farmingPreference)
            && Objects.equals(this.explorationPreference, profile.explorationPreference);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
            this.storagePreference,
            this.gatherPreference,
            this.farmingPreference,
            this.explorationPreference,
            this.storageOwnerBias,
            this.storageContainerBias,
            this.observedCommands
        );
    }
}
