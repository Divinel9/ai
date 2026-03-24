package dev.aicompanion.mod.combat.skill;

import dev.aicompanion.mod.dialogue.skill.AbstractSkill;
import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import dev.aicompanion.mod.dialogue.skill.SkillContext;
import dev.aicompanion.mod.dialogue.skill.SkillResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

public final class DefensiveRetreatSkill extends AbstractSkill {
    public static final double RETREAT_HEALTH_RATIO = 0.3D;
    public static final double SAFE_RETREAT_DISTANCE = 15.0D;

    public DefensiveRetreatSkill() {
        super("defensive_retreat", "skill:combat:defensive_retreat", SkillCategory.COMBAT, 1);
    }

    @Override
    protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
        long startedAt = startedAt();
        Entity target = resolveTarget(companion, context);
        if (target == null) {
            return failure("combat:skill:defensive_retreat:missing_target", startedAt, "missing_target");
        }
        double healthRatio = companion.getHealth() / Math.max(1.0D, companion.getMaxHealth());
        if (healthRatio > RETREAT_HEALTH_RATIO) {
            return failure("combat:skill:defensive_retreat:not_needed", startedAt, "health_not_low");
        }
        Vec3d away = companion.getPos().subtract(target.getPos());
        if (away.lengthSquared() <= 0.0D) {
            away = new Vec3d(1.0D, 0.0D, 0.0D);
        }
        away = away.normalize();
        companion.getNavigation().startMovingTo(companion.getX() + away.x * SAFE_RETREAT_DISTANCE, companion.getY(), companion.getZ() + away.z * SAFE_RETREAT_DISTANCE, 1.3D);
        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:skill:defensive_retreat");
        return output("combat:skill:defensive_retreat", startedAt, mapOutput("health_ratio", healthRatio));
    }
}
