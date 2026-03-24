package dev.aicompanion.mod.entity;

import static org.junit.jupiter.api.Assertions.*;
import dev.aicompanion.mod.ai.personality.PersonalityType;
import org.junit.jupiter.api.Test;

final class CompanionSkinSelectorTest {
    @Test void allPersonalitiesReturnValidPath() {
        for (PersonalityType t : PersonalityType.values()) {
            assertTrue(CompanionSkinSelector.isValidPath(CompanionSkinSelector.texturePath(t)));
        }
    }

    @Test void nullReturnsDefault() {
        assertEquals(CompanionSkinSelector.defaultTexturePath(), CompanionSkinSelector.texturePath(null));
    }

    @Test void pathStartsWithTexturesEntity() {
        assertTrue(CompanionSkinSelector.texturePath(PersonalityType.BRAVE).startsWith("textures/entity/"));
    }

    @Test void pathEndsPng() {
        assertTrue(CompanionSkinSelector.texturePath(PersonalityType.LOYAL).endsWith(".png"));
    }

    @Test void invalidPathDetected() {
        assertFalse(CompanionSkinSelector.isValidPath("bad/path.jpg"));
    }
}
