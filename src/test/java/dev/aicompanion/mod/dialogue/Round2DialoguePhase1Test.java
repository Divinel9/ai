package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class Round2DialoguePhase1Test {
    @Test
    void biomeCommentaryFlagsDiscoveryWhenRareMobSeen() {
        BiomeCommentary commentary = new BiomeCommentary();
        assertEquals("discovery", commentary.comment("jungle", false, 0.8D, true).focus());
    }

    @Test
    void hungerCommentarySuggestsEatingWhenLow() {
        HungerCommentary commentary = new HungerCommentary();
        assertTrue(commentary.comment(0.3D, true, true).shouldEat());
    }

    @Test
    void levelUpCommentaryMarksMilestoneAtHighLevel() {
        LevelUpCommentary commentary = new LevelUpCommentary();
        assertEquals("milestone", commentary.comment(35, "combat", false).focus());
    }
}
