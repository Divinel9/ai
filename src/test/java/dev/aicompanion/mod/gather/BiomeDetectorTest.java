package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class BiomeDetectorTest {

    @Test
    void desertHintFindsWater() {
        assertEquals("env:biome_action:find_water", BiomeDetector.BiomeCategory.DESERT.getActionHint());
    }

    @Test
    void netherHintRequestsFireResistance() {
        assertEquals("env:biome_action:fire_resistance", BiomeDetector.BiomeCategory.NETHER.getActionHint());
    }

    @Test
    void everyBiomeCategoryHasActionHint() {
        for (BiomeDetector.BiomeCategory category : BiomeDetector.BiomeCategory.values()) {
            assertFalse(category.getActionHint().isBlank());
        }
    }

    @Test
    void biomeMaterialDetectionMatchesConfiguredFamilies() {
        assertEquals(java.util.List.of("sandstone", "cactus"), BiomeDetector.getAvailableMaterials("desert"));
        assertTrue(BiomeDetector.getAvailableMaterials("taiga").contains("spruce"));
        assertTrue(BiomeDetector.getAvailableMaterials("unknown").contains("oak"));
    }
}
