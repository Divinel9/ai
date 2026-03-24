package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class PlayerCareDialogueTest {
    @Test void testLowHealthCare() { assertEquals("dialogue:care:low_health", new PlayerCareDialogue().checkPlayerHealth(0.29D)); }
    @Test void testRecoveryRelief() { assertEquals("dialogue:care:relief", new PlayerCareDialogue().checkPlayerRecovery(0.2D, 0.85D)); }
}
