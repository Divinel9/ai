package dev.aicompanion.mod.task.skill;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.task.codegen.CodeGenerationEngine;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class SkillLifecycleManagerTest {
    @Test
    void applyDecayAndRecordUsageAdjustsSuccessRate() {
        SkillLibrary library = new SkillLibrary();
        long old = System.currentTimeMillis() - (SkillLifecycleManager.DECAY_INTERVAL_TICKS * 50L) - 1000L;
        SkillRecord skill = new SkillRecord(
            "mine_old_stone",
            "mine old stone",
            "status:skill.execute:mining:start\nrequire:item=stone_pickaxe\nreturn:skill.execute:mining:done",
            Map.of(),
            0.8D,
            1,
            old,
            old,
            SkillRegistry.SkillCategory.MINING,
            Set.of("generated"),
            List.of()
        );
        library.store(skill);
        SkillLifecycleManager manager = new SkillLifecycleManager();

        manager.applyDecay(library);
        double decayed = library.retrieve(skill.name()).successRate();
        assertTrue(decayed < 0.8D);

        manager.recordUsage(skill.name(), library);
        assertTrue(library.retrieve(skill.name()).successRate() >= decayed);
    }

    @Test
    void autoImproveRewritesLowSuccessSkill() {
        SkillLibrary library = new SkillLibrary();
        SkillRecord weak = new SkillRecord(
            "fight_zombie_badly",
            "fight zombie badly",
            "status:skill.execute:combat:start\nreturn:skill.execute:combat:done",
            Map.of(),
            0.2D,
            1,
            1L,
            1L,
            SkillRegistry.SkillCategory.COMBAT,
            Set.of("generated"),
            List.of()
        );
        library.store(weak);
        CodeGenerationEngine codeGenerationEngine = new CodeGenerationEngine();
        codeGenerationEngine.attach(null, library);
        SkillLifecycleManager manager = new SkillLifecycleManager();

        manager.autoImprove(library, codeGenerationEngine, null);

        SkillRecord improved = library.retrieve(weak.name());
        assertNotNull(improved);
        assertTrue(improved.version() >= 2);
        assertTrue(improved.successRate() >= 0.45D);
    }

    @Test
    void retireSkillMovesItOutOfRegistry() {
        SkillLibrary library = new SkillLibrary();
        long old = System.currentTimeMillis() - ((long) SkillLifecycleManager.RETIRE_UNUSED_DAYS * 86400000L) - 1000L;
        SkillRecord stale = new SkillRecord(
            "stale_skill",
            "stale skill",
            "status:skill.execute:utility:start\nreturn:skill.execute:utility:done",
            Map.of(),
            0.05D,
            1,
            old,
            old,
            SkillRegistry.SkillCategory.UTILITY,
            Set.of("generated"),
            List.of()
        );
        library.store(stale);
        SkillLifecycleManager manager = new SkillLifecycleManager();

        SkillRecord retired = manager.retireSkill(stale.name(), library);

        assertNotNull(retired);
        assertEquals(0, library.registry().size());
        assertTrue(manager.retiredSkills().containsKey(stale.name()));
    }
}
