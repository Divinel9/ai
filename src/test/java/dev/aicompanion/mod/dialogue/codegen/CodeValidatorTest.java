package dev.aicompanion.mod.dialogue.codegen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CodeValidatorTest {
    @Test
    void acceptsSafeMethodStructure() {
        CodeValidator validator = new CodeValidator();
        GeneratedCode code = new GeneratedCode(
            """
            public SkillResult execute(SkillContext context) {
                status("dialogue:codegen:test");
                return SkillResult.success("dialogue:codegen:ok");
            }
            """,
            "execute",
            java.util.List.of(),
            java.util.List.of(),
            false
        );

        assertTrue(validator.validate(code).valid());
    }

    @Test
    void rejectsForbiddenApis() {
        CodeValidator validator = new CodeValidator();
        GeneratedCode code = new GeneratedCode(
            """
            public SkillResult execute(SkillContext context) {
                System.exit(0);
                return SkillResult.success("dialogue:codegen:ok");
            }
            """,
            "execute",
            java.util.List.of(),
            java.util.List.of(),
            false
        );

        assertFalse(validator.validate(code).valid());
    }

    @Test
    void rejectsUnknownRegistryIds() {
        CodeValidator validator = new CodeValidator();
        GeneratedCode code = new GeneratedCode(
            """
            public SkillResult execute(SkillContext context) {
                requireItem("minecraft:not_real_item", 1);
                return SkillResult.success("dialogue:codegen:ok");
            }
            """,
            "execute",
            java.util.List.of("minecraft:not_real_item"),
            java.util.List.of(),
            false
        );

        assertFalse(validator.validate(code).valid());
    }
}
