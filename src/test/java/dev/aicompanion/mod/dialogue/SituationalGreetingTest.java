package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import org.junit.jupiter.api.Test;

final class SituationalGreetingTest {
    @Test
    void marksPostCombatGreetingForFollowUp() {
        SituationalGreeting greeting = new SituationalGreeting();
        SituationalGreeting.GreetingLine line = greeting.greet(
            SituationalGreeting.Situation.POST_COMBAT,
            12000L,
            true,
            true,
            SocialStyle.ADAPTIVE
        );
        assertEquals("post_combat", line.context());
        assertTrue(line.followUp());
    }
}
