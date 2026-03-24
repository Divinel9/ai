package dev.aicompanion.mod.ai.personality;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class PersonalityStatusEmitterTest {
    @Test void curiousEmit() { assertEquals("personality:trait=curious:influence=explore", new PersonalityStatusEmitter().emit(PersonalityType.CURIOUS, "explore")); }
    @Test void braveEmit() { assertEquals("personality:trait=brave:influence=attack", new PersonalityStatusEmitter().emit(PersonalityType.BRAVE, "attack")); }
    @Test void summaryFormat() { assertTrue(new PersonalityStatusEmitter().emitSummary(PersonalityType.LOYAL).startsWith("personality:summary:type=loyal:trust_mod=1.5")); }
    @Test void testCuriousQuestion() { assertEquals("personality:curious:question", new PersonalityStatusEmitter().emitCuriousQuestion()); }
}
