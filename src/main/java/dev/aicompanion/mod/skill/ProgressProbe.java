package dev.aicompanion.mod.skill;

import dev.aicompanion.mod.entity.CompanionEntity;

@FunctionalInterface
public interface ProgressProbe {
    /**
     * Measure current progress of a skill.
     * Returns a value between 0.0 and 1.0, or -1.0 if progress is unknown.
     */
    float measure(CompanionEntity companion, SkillContext ctx);

    ProgressProbe NONE = (c, ctx) -> -1f;
}
