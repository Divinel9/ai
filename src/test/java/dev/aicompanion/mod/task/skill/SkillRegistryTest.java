package dev.aicompanion.mod.task.skill;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class SkillRegistryTest {
    @Test
    void registryIndexesCategoryTagsAndPatterns() {
        SkillRegistry registry = new SkillRegistry();
        registry.register(new SkillRecord("mine_iron", "skill.mine.iron", "status:ok", Map.of(), 0.8D, 1, 1L, 5L, SkillRegistry.SkillCategory.MINING, Set.of("ore"), List.of()));
        registry.register(new SkillRecord("fight_skeleton", "skill.fight.skeleton", "status:ok", Map.of(), 0.4D, 1, 2L, 8L, SkillRegistry.SkillCategory.COMBAT, Set.of("ranged"), List.of()));
        assertEquals(1, registry.getByCategory(SkillRegistry.SkillCategory.MINING).size());
        assertEquals(1, registry.findByTag("ore").size());
        assertEquals("fight_skeleton", registry.findByNamePattern("skeleton").get(0).name());
        assertEquals("mine_iron", registry.getTopSkills(1).get(0).name());
        assertEquals("fight_skeleton", registry.getBottomSkills(1).get(0).name());
        assertEquals("fight_skeleton", registry.getRecentlyUsed(1).get(0).name());
        assertFalse(registry.getUnusedSince(7L).isEmpty());
    }

    @Test
    void circularDependenciesAreRejected() {
        SkillRegistry registry = new SkillRegistry();
        registry.register(new SkillRecord("base", "skill.base", "status:ok", Map.of(), 0.5D, 1, 1L, 1L, SkillRegistry.SkillCategory.UTILITY, Set.of(), List.of()));
        registry.register(new SkillRecord("mid", "skill.mid", "status:ok", Map.of(), 0.5D, 1, 1L, 1L, SkillRegistry.SkillCategory.UTILITY, Set.of(), List.of("base")));
        assertThrows(IllegalArgumentException.class, () -> registry.register(
            new SkillRecord("base", "skill.base", "status:ok", Map.of(), 0.5D, 1, 1L, 1L, SkillRegistry.SkillCategory.UTILITY, Set.of(), List.of("mid"))
        ));
    }

    @Test
    void duplicateDetectionFindsSimilarCode() {
        SkillRegistry registry = new SkillRegistry();
        registry.register(new SkillRecord("skill_a", "desc", "status:ok\ncall:mine_iron", Map.of(), 0.5D, 1, 1L, 1L, SkillRegistry.SkillCategory.MINING, Set.of(), List.of()));
        registry.register(new SkillRecord("skill_b", "desc", "status:ok\ncall:mine_iron", Map.of(), 0.5D, 1, 2L, 2L, SkillRegistry.SkillCategory.MINING, Set.of(), List.of()));
        assertEquals(1, registry.findDuplicates().size());
    }
}
