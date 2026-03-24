package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import org.junit.jupiter.api.Test;

final class VillagerInteractionDialogueTest {
    @Test
    void urgesBuyingDiscountedTrades() {
        VillagerInteractionDialogue dialogue = new VillagerInteractionDialogue();
        VillagerInteractionDialogue.TradeLine line = dialogue.describeTrade(
            "librarian",
            true,
            20,
            true,
            SocialStyle.ADAPTIVE
        );
        assertEquals("buy_now", line.action());
    }
}
