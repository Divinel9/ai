package dev.aicompanion.mod.task.skill;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class SkillValidatorTest {
    @Test
    void validatorRejectsInvalidApiAndInfiniteLoop() {
        SkillValidator validator = new SkillValidator();
        SkillValidator.ValidationResult result = validator.validate("while(true) {\nSystem.exit(0);\n}");
        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(error -> error.contains("api_forbidden")));
        assertTrue(result.errors().stream().anyMatch(error -> error.contains("infinite_loop")));
    }

    @Test
    void validatorAcceptsDslStyleCode() {
        SkillValidator validator = new SkillValidator();
        SkillValidator.ValidationResult result = validator.validate("status:skill.execute:ok\nrequire:item=diamond:1\ncall:mine_diamond");
        assertTrue(result.valid());
    }
}
