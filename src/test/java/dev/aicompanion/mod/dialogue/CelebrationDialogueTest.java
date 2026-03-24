package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import org.junit.jupiter.api.Test;

final class CelebrationDialogueTest {
    @Test
    void composesBossCelebrationWithLootFollowUp() {
        CelebrationDialogue dialogue = new CelebrationDialogue();
        CelebrationDialogue.CelebrationLine line = dialogue.composeCelebration(
            CelebrationDialogue.CelebrationType.BOSS_KILL,
            "wither",
            EmotionState.EXCITED,
            SocialStyle.ADAPTIVE
        );
        assertEquals("loot", line.followUp());
        assertEquals(5, line.energy());
    }
}
