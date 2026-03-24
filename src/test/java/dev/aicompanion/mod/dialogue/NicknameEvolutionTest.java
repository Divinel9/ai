package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import org.junit.jupiter.api.Test;

final class NicknameEvolutionTest {
    @Test
    void escalatesNicknameTierWithAffinity() {
        NicknameEvolution evolution = new NicknameEvolution();
        NicknameEvolution.NurturedNickname nickname = evolution.evolveNickname(90, 4, true, SocialStyle.FAITHFUL);
        assertEquals("close", nickname.tier());
    }
}
