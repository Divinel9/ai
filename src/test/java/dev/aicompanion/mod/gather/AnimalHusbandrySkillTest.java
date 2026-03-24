package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class AnimalHusbandrySkillTest {
    @Test
    void testAddExperienceAndLevel() {
        AnimalHusbandrySkill skill = new AnimalHusbandrySkill();
        skill.addExperience("breed", 40);
        skill.addExperience("heal", 20);

        assertEquals(1, skill.getLevel());
        assertEquals("animal:husbandry_skill:xp=140:level=1", skill.emitCode());
    }
}
