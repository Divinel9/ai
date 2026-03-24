package dev.aicompanion.mod.entity;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class CompanionArmorEquipperTest {
    @Test void ironBetterThanLeather() {
        assertTrue(CompanionArmorEquipper.shouldReplace("leather", "iron"));
    }

    @Test void leatherNotBetterThanIron() {
        assertFalse(CompanionArmorEquipper.shouldReplace("iron", "leather"));
    }

    @Test void diamondBetterThanIron() {
        assertTrue(CompanionArmorEquipper.armorTier("diamond") > CompanionArmorEquipper.armorTier("iron"));
    }

    @Test void unknownMaterialReturnsMinusOne() {
        assertEquals(-1, CompanionArmorEquipper.armorTier("wood"));
    }

    @Test void bestMaterialPicks() {
        assertEquals("diamond", CompanionArmorEquipper.bestMaterial("diamond", "iron"));
    }
}
