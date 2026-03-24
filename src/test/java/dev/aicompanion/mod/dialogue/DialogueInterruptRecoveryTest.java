package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import org.junit.jupiter.api.Test;

final class DialogueInterruptRecoveryTest {
    @Test
    void requestsRecapAfterLongSilence() {
        DialogueInterruptRecovery recovery = new DialogueInterruptRecovery();
        DialogueInterruptRecovery.RecoveryPlan plan = recovery.recover("mining", "combat", 400L, false, SocialStyle.ADAPTIVE);
        assertTrue(plan.needsRecap());
        assertEquals("mining", plan.resumeTopic());
    }
}
