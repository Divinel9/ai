package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.entity.CompanionEntity;

public interface Skill {
    String getName();
    String getDescription();
    SkillCategory getCategory();
    int getVersion();
    SkillResult execute(CompanionEntity companion, SkillContext context);

    default boolean supports(CompanionEntity companion, SkillContext context) {
        return companion != null;
    }

    default long cooldownTicks() {
        return 0L;
    }
}
