package dev.aicompanion.mod.ai.personality;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

final class PersonalityConflictTest {
    @Test void braveConflict() { assertEquals("personality:conflict:brave_but_endangered", new PersonalityConflict().evaluateConflict(PersonalityType.BRAVE, "endangered").orElseThrow()); }
    @Test void cautiousConflict() { assertEquals("personality:conflict:cautious_but_must_follow", new PersonalityConflict().evaluateConflict(PersonalityType.CAUTIOUS, "must_follow").orElseThrow()); }
    @Test void curiousNoConflict() { assertTrue(new PersonalityConflict().evaluateConflict(PersonalityType.CURIOUS, "whatever").isEmpty()); }
    @Test void testConflictStatusCode() { assertEquals("personality:conflict:brave_afraid", new PersonalityConflict().getConflictStatusCode(PersonalityType.BRAVE, EmotionState.AFRAID)); }
}
