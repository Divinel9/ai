package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class Round2DialoguePhase4Test {
    @Test
    void endTipGeneratorFocusesCrystalsFirst() {
        EndTipGenerator generator = new EndTipGenerator();
        assertEquals("break_crystals", generator.tip(true, true, false).focus());
    }

    @Test
    void weatherDialogueReactorFlagsStormFocus() {
        WeatherDialogueReactor reactor = new WeatherDialogueReactor();
        assertEquals("storm", reactor.react("rain", true, true).focus());
    }

    @Test
    void deathComfortDialogueKeepsRecoveryHopeWhenGearRecoverable() {
        DeathComfortDialogue dialogue = new DeathComfortDialogue();
        assertEquals(true, dialogue.comfort(true, false, true).recoveryHope());
    }
}
