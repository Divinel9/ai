package dev.aicompanion.mod.ai.personality;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class PersonalityDialogueStyleTest {
    @Test void curiousStyle() { assertEquals("dialogue:style=inquisitive", new PersonalityDialogueStyle().getDialogueStyle(PersonalityType.CURIOUS)); }
    @Test void loyalStyle() { assertEquals("dialogue:style=devoted", new PersonalityDialogueStyle().getDialogueStyle(PersonalityType.LOYAL)); }
    @Test void questionRates() { PersonalityDialogueStyle s = new PersonalityDialogueStyle(); assertEquals(0.4D, s.getQuestionRate(PersonalityType.CURIOUS)); assertEquals(0.1D, s.getQuestionRate(PersonalityType.BRAVE)); }
    @Test void testDialogueTone() {
        PersonalityDialogueStyle style = new PersonalityDialogueStyle();
        assertEquals("personality:tone:brave", style.getDialogueTone(PersonalityType.BRAVE));
        assertEquals("personality:tone:cautious", style.getDialogueTone(PersonalityType.CAUTIOUS));
    }
}
