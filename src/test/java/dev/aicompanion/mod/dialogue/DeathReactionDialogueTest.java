package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import org.junit.jupiter.api.Test;

final class DeathReactionDialogueTest {
    @Test
    void suggestsRecoveryAfterPlayerDeath() {
        DeathReactionDialogue dialogue = new DeathReactionDialogue();
        DeathReactionDialogue.DeathLine line = dialogue.react(
            DeathReactionDialogue.Subject.PLAYER,
            false,
            1,
            SocialStyle.ADAPTIVE
        );
        assertEquals("recover_items", line.followUp());
    }
}
