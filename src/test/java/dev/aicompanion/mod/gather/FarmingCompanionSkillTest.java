package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingCompanionSkillTest {
    @Test
    void testGetSkillModifier() {
        FarmingCompanionSkill skill = new FarmingCompanionSkill();

        assertEquals(1.0D, skill.getSkillModifier(0));
        assertEquals(1.25D, skill.getSkillModifier(5));
        assertEquals("farm:skill:level=5:modifier=1.25", skill.emitCode(5));
    }
}
