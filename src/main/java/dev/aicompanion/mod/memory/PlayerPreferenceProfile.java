package dev.aicompanion.mod.memory;

public record PlayerPreferenceProfile(
    String storagePreference,
    String gatherPreference,
    String farmingPreference,
    String explorationPreference,
    double storageOwnerBias,
    double storageContainerBias,
    int observedCommands
) {
}
