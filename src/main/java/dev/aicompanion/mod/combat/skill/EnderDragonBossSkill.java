package dev.aicompanion.mod.combat.skill;

import dev.aicompanion.mod.dialogue.skill.AbstractSkill;
import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import dev.aicompanion.mod.dialogue.skill.SkillContext;
import dev.aicompanion.mod.dialogue.skill.SkillResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;

public final class EnderDragonBossSkill extends AbstractSkill {
    public static final double DRAGON_LANDING_ATTACK_RANGE = 4.0D;

    public EnderDragonBossSkill() {
        super("ender_dragon_boss", "skill:combat:dragon", SkillCategory.COMBAT, 1);
    }

    @Override
    protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
        long startedAt = startedAt();
        if (!(resolveTarget(companion, context) instanceof EnderDragonEntity dragon)) {
            return failure("combat:skill:dragon:missing_target", startedAt, "missing_target");
        }
        companion.setTarget(dragon);
        companion.getNavigation().startMovingTo(dragon, 1.0D);
        if (companion.canSee(dragon) && companion.distanceTo(dragon) <= DRAGON_LANDING_ATTACK_RANGE) {
            companion.swingHand(Hand.MAIN_HAND);
            if (companion.getWorld() instanceof ServerWorld serverWorld) companion.tryAttack(serverWorld, dragon);
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:skill:dragon:engage");
        return output("combat:skill:dragon:engage", startedAt, mapOutput("distance", companion.distanceTo(dragon)));
    }
}
