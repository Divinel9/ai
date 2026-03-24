package dev.aicompanion.mod.combat.skill;

import dev.aicompanion.mod.dialogue.skill.AbstractSkill;
import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import dev.aicompanion.mod.dialogue.skill.SkillContext;
import dev.aicompanion.mod.dialogue.skill.SkillResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

public final class CreeperCombatSkill extends AbstractSkill {
    public static final double CREEPER_SAFE_DISTANCE = 3.0D;

    public CreeperCombatSkill() {
        super("creeper_combat", "skill:combat:creeper", SkillCategory.COMBAT, 1);
    }

    @Override
    protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
        long startedAt = startedAt();
        if (!(resolveTarget(companion, context) instanceof CreeperEntity creeper)) {
            return failure("combat:skill:creeper:missing_target", startedAt, "missing_target");
        }
        double distance = companion.distanceTo(creeper);
        companion.setTarget(creeper);
        if (distance < CREEPER_SAFE_DISTANCE) {
            Vec3d away = companion.getPos().subtract(creeper.getPos());
            if (away.lengthSquared() <= 0.0D) {
                away = new Vec3d(1.0D, 0.0D, 0.0D);
            }
            away = away.normalize();
            companion.getNavigation().startMovingTo(companion.getX() + away.x * CREEPER_SAFE_DISTANCE, companion.getY(), companion.getZ() + away.z * CREEPER_SAFE_DISTANCE, 1.2D);
            companion.getBehaviorSettings().setLastWorkCycleSummary("combat:skill:creeper:retreat");
            return output("combat:skill:creeper:retreat", startedAt, mapOutput("distance", distance));
        }
        companion.getNavigation().startMovingTo(creeper, 1.15D);
        if (companion.canSee(creeper) && distance <= 4.0D) {
            companion.swingHand(Hand.MAIN_HAND);
            if (companion.getWorld() instanceof ServerWorld serverWorld) companion.tryAttack(serverWorld, creeper);
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:skill:creeper:engage");
        return output("combat:skill:creeper:engage", startedAt, mapOutput("distance", distance));
    }
}
