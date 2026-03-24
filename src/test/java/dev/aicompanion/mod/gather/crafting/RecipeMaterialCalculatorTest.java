package dev.aicompanion.mod.gather.crafting;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class RecipeMaterialCalculatorTest {
    @Test
    void calculatesDiamondPickaxeMaterials() {
        Map<String, Integer> materials = RecipeMaterialCalculator.calculateMaterials("diamond_pickaxe", 1);

        assertEquals(3, materials.get("diamond"));
        assertEquals(2, materials.get("stick"));
    }
}
