package dev.aicompanion.mod.dialogue.curriculum;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record WorldState(
    String biome,
    long timeOfDay,
    List<String> nearbyEnemyTypes,
    String inventoryQuality,
    String equipmentTier,
    double companionHealth,
    Map<String, Integer> availableResources
) {
    public WorldState {
        biome = biome == null ? "" : biome;
        nearbyEnemyTypes = nearbyEnemyTypes == null ? List.of() : List.copyOf(nearbyEnemyTypes);
        inventoryQuality = inventoryQuality == null ? "" : inventoryQuality;
        equipmentTier = equipmentTier == null ? "" : equipmentTier;
        companionHealth = Math.max(0.0D, companionHealth);
        availableResources = availableResources == null ? Map.of() : Map.copyOf(new LinkedHashMap<>(availableResources));
    }

    public boolean isDangerous() {
        return !this.nearbyEnemyTypes.isEmpty() || this.companionHealth < 8.0D;
    }
}
