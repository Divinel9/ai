package dev.aicompanion.mod.ai.personality;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class PersonalityIntroductionTest {
    @Test void firstCallIntroduces() { assertTrue(new PersonalityIntroduction().tryIntroduce(PersonalityType.BRAVE).isPresent()); }
    @Test void secondCallEmpty() { PersonalityIntroduction i = new PersonalityIntroduction(); i.tryIntroduce(PersonalityType.BRAVE); assertTrue(i.tryIntroduce(PersonalityType.BRAVE).isEmpty()); }
    @Test void resetAllowsAgain() { PersonalityIntroduction i = new PersonalityIntroduction(); i.tryIntroduce(PersonalityType.BRAVE); i.reset(); assertTrue(i.tryIntroduce(PersonalityType.BRAVE).isPresent()); }
    @Test void testIntroStatusCode() { assertEquals("personality:introduce:brave", new PersonalityIntroduction().getIntroductionStatusCode(PersonalityType.BRAVE)); }
}
