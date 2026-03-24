package dev.aicompanion.mod.dialogue.codegen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.dialogue.skill.SkillContext;
import dev.aicompanion.mod.dialogue.skill.SkillLibrary;
import dev.aicompanion.mod.dialogue.skill.SkillResult;
import java.util.List;
import org.junit.jupiter.api.Test;

final class CodeExecutorTest {
    @Test
    void executesSimpleGeneratedCodeWithoutGameThread() {
        CodeExecutor executor = new CodeExecutor();
        SkillResult result = executor.execute(
            new GeneratedCode(
                """
                public SkillResult execute(SkillContext context) {
                    status("dialogue:codegen:test");
                    setOutput("mode", "test");
                    return SkillResult.success("dialogue:codegen:ok");
                }
                """,
                "execute",
                List.of(),
                List.of(),
                true
            ),
            null,
            new SkillLibrary(),
            SkillContext.empty()
        );

        assertTrue(result.success());
        assertEquals("dialogue:codegen:ok", result.statusCode());
        assertEquals("test", result.output().get("mode"));
    }

    @Test
    void requireVisibleEntityFailsWhenNoPerceptionExists() {
        CodeExecutor executor = new CodeExecutor();
        SkillResult result = executor.execute(
            new GeneratedCode(
                """
                public SkillResult execute(SkillContext context) {
                    requireVisibleEntity("minecraft:zombie", 1);
                    return SkillResult.success("dialogue:codegen:ok");
                }
                """,
                "execute",
                List.of(),
                List.of(),
                true
            ),
            null,
            new SkillLibrary(),
            SkillContext.empty()
        );

        assertFalse(result.success());
        assertEquals("codegen:execute:missing_entity", result.statusCode());
    }
}
