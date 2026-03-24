package dev.aicompanion.mod.combat.skill;

import dev.aicompanion.mod.dialogue.skill.AbstractSkill;
import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import dev.aicompanion.mod.dialogue.skill.SkillContext;
import dev.aicompanion.mod.dialogue.skill.SkillResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.mob.HostileEntity;

public final class GroupCombatSkill extends AbstractSkill {
    public static final int GROUP_ENEMY_THRESHOLD = 3;

    public GroupCombatSkill() {
        super("group_combat", "skill:combat:group", SkillCategory.COMBAT, 1);
    }

    @Override
    protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
        long startedAt = startedAt();
        int count = companion.getWorld().getEntitiesByClass(HostileEntity.class, companion.getBoundingBox().expand(10.0D), hostile -> hostile.isAlive()).size();
        String status = count >= GROUP_ENEMY_THRESHOLD ? "combat:skill:group:engage" : "combat:skill:group:idle";
        companion.getBehaviorSettings().setLastWorkCycleSummary(status);
        return count >= GROUP_ENEMY_THRESHOLD
            ? output(status, startedAt, mapOutput("hostiles", count))
            : failure(status, startedAt, "insufficient_group_pressure");
    }
}
