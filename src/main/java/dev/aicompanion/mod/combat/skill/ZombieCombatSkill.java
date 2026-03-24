package dev.aicompanion.mod.combat.skill;

import dev.aicompanion.mod.dialogue.skill.AbstractSkill;
import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import dev.aicompanion.mod.dialogue.skill.SkillContext;
import dev.aicompanion.mod.dialogue.skill.SkillResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;

public final class ZombieCombatSkill extends AbstractSkill {
    public static final int ZOMBIE_GROUP_THRESHOLD = 3;

    public ZombieCombatSkill() {
        super("zombie_combat", "skill:combat:zombie", SkillCategory.COMBAT, 1);
    }

    @Override
    protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
        long startedAt = startedAt();
        if (!(resolveTarget(companion, context) instanceof ZombieEntity zombie)) {
            return failure("combat:skill:zombie:missing_target", startedAt, "missing_target");
        }
        long nearbyZombies = companion.getWorld().getEntitiesByClass(HostileEntity.class, companion.getBoundingBox().expand(8.0D), hostile -> hostile instanceof ZombieEntity && hostile.isAlive()).size();
        companion.setTarget(zombie);
        companion.getNavigation().startMovingTo(zombie, nearbyZombies >= ZOMBIE_GROUP_THRESHOLD ? 0.95D : 1.2D);
        if (companion.canSee(zombie) && companion.distanceTo(zombie) <= 3.0D) {
            companion.swingHand(Hand.MAIN_HAND);
            if (companion.getWorld() instanceof ServerWorld serverWorld) companion.tryAttack(serverWorld, zombie);
        }
        String status = nearbyZombies >= ZOMBIE_GROUP_THRESHOLD ? "combat:skill:zombie:group" : "combat:skill:zombie:single";
        companion.getBehaviorSettings().setLastWorkCycleSummary(status);
        return output(status, startedAt, mapOutput("group_size", nearbyZombies));
    }
}
