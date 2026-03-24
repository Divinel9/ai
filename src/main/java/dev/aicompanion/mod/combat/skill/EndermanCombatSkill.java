package dev.aicompanion.mod.combat.skill;

import dev.aicompanion.mod.dialogue.skill.AbstractSkill;
import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import dev.aicompanion.mod.dialogue.skill.SkillContext;
import dev.aicompanion.mod.dialogue.skill.SkillResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;

public final class EndermanCombatSkill extends AbstractSkill {
    public static final double ENDERMAN_LOOK_DOWN_PITCH = 70.0D;

    public EndermanCombatSkill() {
        super("enderman_combat", "skill:combat:enderman", SkillCategory.COMBAT, 1);
    }

    @Override
    protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
        long startedAt = startedAt();
        if (!(resolveTarget(companion, context) instanceof EndermanEntity enderman)) {
            return failure("combat:skill:enderman:missing_target", startedAt, "missing_target");
        }
        companion.setPitch((float) ENDERMAN_LOOK_DOWN_PITCH);
        companion.setTarget(enderman);
        companion.getNavigation().startMovingTo(enderman, 1.0D);
        if (companion.distanceTo(enderman) <= 3.0D && companion.canSee(enderman)) {
            companion.swingHand(Hand.MAIN_HAND);
            if (companion.getWorld() instanceof ServerWorld serverWorld) companion.tryAttack(serverWorld, enderman);
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:skill:enderman:look_down");
        return output("combat:skill:enderman:look_down", startedAt, mapOutput("pitch", ENDERMAN_LOOK_DOWN_PITCH));
    }
}
