package dev.aicompanion.mod.task.codegen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.task.skill.SkillLibrary;
import dev.aicompanion.mod.task.skill.SkillRecord;
import dev.aicompanion.mod.task.skill.SkillRegistry;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class CodeGenerationEngineTest {
    @Test
    void generateWithRetryStoresValidatedSkillWhenSandboxPasses() {
        SkillLibrary library = new SkillLibrary();
        CodeGenerationEngine engine = new CodeGenerationEngine();
        engine.attach(null, library);

        GeneratedCode generated = engine.generateWithRetry(
            "mine iron safely",
            Map.of(
                "skill_library", library,
                "inventory_items", Map.of("stone_pickaxe", 1),
                "position", BlockPos.ORIGIN,
                "visible_entities", List.of(),
                "nearby_blocks", List.of("stone", "iron_ore")
            )
        );

        assertTrue(generated.validated());
        assertFalse(library.registry().allSkills().isEmpty());
    }

    @Test
    void promptIncludesRelevantSkillsAndApiDocs() {
        SkillLibrary library = new SkillLibrary();
        library.store(new SkillRecord(
            "mine_coal",
            "mine coal safely",
            "status:skill.execute:mining:start\nrequire:item=stone_pickaxe\nreturn:skill.execute:mining:done",
            Map.of(),
            0.7D,
            1,
            1L,
            1L,
            SkillRegistry.SkillCategory.MINING,
            Set.of("generated"),
            List.of()
        ));
        CodeGenerationEngine engine = new CodeGenerationEngine();
        engine.attach(null, library);

        String prompt = engine.buildCodeGenPrompt("mine coal safely", Map.of("skill_library", library));
        assertTrue(prompt.contains("require:item"));
        assertTrue(prompt.contains("mine_coal"));
    }

    @Test
    void fixCodeAddsInventoryGuardForMissingItemFailures() {
        CodeGenerationEngine engine = new CodeGenerationEngine();
        String fixed = engine.fixCode(
            "status:skill.execute:mining:start\nreturn:skill.execute:mining:done",
            dev.aicompanion.mod.task.skill.SkillExecutionResult.failure("skill.precondition:missing_item", 0L, Map.of()),
            dev.aicompanion.mod.task.verification.SelfVerificationEngine.EnvironmentFeedback.empty()
        );
        assertTrue(fixed.contains("require:item=stone_pickaxe"));
    }
}
