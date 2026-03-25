package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;

public final class StaySkill implements Skill {
    @Override
    public String name() { return "stay"; }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        companion.getNavigation().stop();
        return SkillResult.running("staying");
    }
}
