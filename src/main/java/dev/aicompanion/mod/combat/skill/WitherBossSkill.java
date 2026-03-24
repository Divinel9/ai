package dev.aicompanion.mod.combat.skill;

import dev.aicompanion.mod.dialogue.skill.AbstractSkill;
import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import dev.aicompanion.mod.dialogue.skill.SkillContext;
import dev.aicompanion.mod.dialogue.skill.SkillResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.boss.WitherEntity;

public final class WitherBossSkill extends AbstractSkill {
    public static final double WITHER_PHASE2_HEALTH_RATIO = 0.5D;

    public WitherBossSkill() {
        super("wither_boss", "skill:combat:wither", SkillCategory.COMBAT, 1);
    }

    @Override
    protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
        long startedAt = startedAt();
        if (!(resolveTarget(companion, context) instanceof WitherEntity wither)) {
            return failure("combat:skill:wither:missing_target", startedAt, "missing_target");
        }
        companion.setTarget(wither);
        double healthRatio = wither.getHealth() / Math.max(1.0D, wither.getMaxHealth());
        String status = healthRatio <= WITHER_PHASE2_HEALTH_RATIO ? "combat:skill:wither:phase2" : "combat:skill:wither:phase1";
        companion.getNavigation().startMovingTo(wither, healthRatio <= WITHER_PHASE2_HEALTH_RATIO ? 1.2D : 0.9D);
        companion.getBehaviorSettings().setLastWorkCycleSummary(status);
        return output(status, startedAt, mapOutput("health_ratio", healthRatio));
    }
}
