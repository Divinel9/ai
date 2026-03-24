package dev.aicompanion.mod.ai.personality;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class PersonalityDialogueFilterTest {
    @Test
    void appliesBraveTone() {
        PersonalityDialogueFilter filter = new PersonalityDialogueFilter();
        PersonalityDialogueFilter.FilteredDialogue dialogue = filter.filter("dialogue:test", PersonalityType.BRAVE, SocialStyle.ADAPTIVE);
        assertEquals("bold", dialogue.tone());
    }
}
