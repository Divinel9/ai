package dev.aicompanion.mod.entity;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

final class CompanionToolSelectorTest {
    @Test void miningSelectsPickaxe() {
        assertEquals("pickaxe", CompanionToolSelector.selectTool("mining"));
    }

    @Test void combatSelectsSword() {
        assertEquals("sword", CompanionToolSelector.selectTool("combat"));
    }

    @Test void unknownSelectsHand() {
        assertEquals("hand", CompanionToolSelector.selectTool("dancing"));
    }

    @Test void nullSelectsHand() {
        assertEquals("hand", CompanionToolSelector.selectTool(null));
    }

    @Test void isToolDetectsPickaxe() {
        assertTrue(CompanionToolSelector.isTool("diamond_pickaxe"));
        assertFalse(CompanionToolSelector.isTool("stick"));
    }
}
