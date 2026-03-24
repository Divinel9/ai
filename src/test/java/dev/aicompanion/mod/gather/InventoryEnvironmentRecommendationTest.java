package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class InventoryEnvironmentRecommendationTest {

    @Test
    void deepMiningRecommendsPickaxe() {
        assertEquals("env:equipment_recommend:pickaxe", InventoryController.recommendEnvironmentEquipment("env:altitude:deep_mining"));
    }

    @Test
    void lavaHazardRecommendsFireResistance() {
        assertEquals("env:equipment_recommend:fire_resistance", InventoryController.recommendEnvironmentEquipment("env:hazard:lava_nearby"));
    }

    @Test
    void unknownStatusHasNoRecommendation() {
        assertEquals("", InventoryController.recommendEnvironmentEquipment("env:unknown"));
    }
}
