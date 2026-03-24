package dev.aicompanion.mod.combat.skill;

import dev.aicompanion.mod.dialogue.skill.AbstractSkill;
import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import dev.aicompanion.mod.dialogue.skill.SkillContext;
import dev.aicompanion.mod.dialogue.skill.SkillResult;
import dev.aicompanion.mod.entity.CompanionEntity;

public final class NightSurvivalSkill extends AbstractSkill {
    public static final int NIGHT_START_TICK = 13000;

    public NightSurvivalSkill() {
        super("night_survival", "skill:combat:night_survival", SkillCategory.COMBAT, 1);
    }

    @Override
    protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
        long startedAt = startedAt();
        long time = companion.getWorld().getTimeOfDay();
        if (time < NIGHT_START_TICK) {
            return failure("combat:skill:night_survival:daytime", startedAt, "daytime");
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:skill:night_survival");
        return output("combat:skill:night_survival", startedAt, mapOutput("time", time));
    }
}
