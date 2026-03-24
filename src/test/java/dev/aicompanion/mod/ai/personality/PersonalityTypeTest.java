package dev.aicompanion.mod.ai.personality;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumSet;
import org.junit.jupiter.api.Test;

final class PersonalityTypeTest {
    @Test void randomEventuallyShowsAll() { EnumSet<PersonalityType> seen = EnumSet.noneOf(PersonalityType.class); for (int i=0;i<200;i++) seen.add(PersonalityType.randomPersonality()); assertEquals(4, seen.size()); }
    @Test void tagFormat() { assertEquals("personality:type=brave", PersonalityType.BRAVE.getTag()); }
    @Test void fromString() { assertEquals(PersonalityType.CURIOUS, PersonalityType.fromString("curious").orElseThrow()); assertTrue(PersonalityType.fromString("unknown").isEmpty()); }
}
