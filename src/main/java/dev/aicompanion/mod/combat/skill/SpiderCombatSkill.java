package dev.aicompanion.mod.combat.skill;

import dev.aicompanion.mod.dialogue.skill.AbstractSkill;
import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import dev.aicompanion.mod.dialogue.skill.SkillContext;
import dev.aicompanion.mod.dialogue.skill.SkillResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;

public final class SpiderCombatSkill extends AbstractSkill {
    public static final int CAVE_SPIDER_POISON_DURATION = 7;

    public SpiderCombatSkill() {
        super("spider_combat", "skill:combat:spider", SkillCategory.COMBAT, 1);
    }

    @Override
    protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
        long startedAt = startedAt();
        if (!(resolveTarget(companion, context) instanceof SpiderEntity spider)) {
            return failure("combat:skill:spider:missing_target", startedAt, "missing_target");
        }
        boolean isNight = companion.getWorld().isNight();
        if (!isNight) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("combat:skill:spider:ignore_day");
            return output("combat:skill:spider:ignore_day", startedAt, mapOutput("night", false));
        }
        companion.setTarget(spider);
        companion.getNavigation().startMovingTo(spider, 1.1D);
        if (companion.canSee(spider) && companion.distanceTo(spider) <= 3.0D) {
            companion.swingHand(Hand.MAIN_HAND);
            if (companion.getWorld() instanceof ServerWorld serverWorld) companion.tryAttack(serverWorld, spider);
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:skill:spider:engage");
        return output("combat:skill:spider:engage", startedAt, mapOutput("night", true));
    }
}
