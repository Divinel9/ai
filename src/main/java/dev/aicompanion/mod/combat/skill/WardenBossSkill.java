package dev.aicompanion.mod.combat.skill;

import dev.aicompanion.mod.dialogue.skill.AbstractSkill;
import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import dev.aicompanion.mod.dialogue.skill.SkillContext;
import dev.aicompanion.mod.dialogue.skill.SkillResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.util.math.Vec3d;

public final class WardenBossSkill extends AbstractSkill {
    public static final double WARDEN_FLEE_DISTANCE = 30.0D;

    public WardenBossSkill() {
        super("warden_boss", "skill:combat:warden", SkillCategory.COMBAT, 1);
    }

    @Override
    protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
        long startedAt = startedAt();
        if (!(resolveTarget(companion, context) instanceof WardenEntity warden)) {
            return failure("combat:skill:warden:missing_target", startedAt, "missing_target");
        }
        Vec3d away = companion.getPos().subtract(warden.getPos());
        if (away.lengthSquared() <= 0.0D) {
            away = new Vec3d(1.0D, 0.0D, 0.0D);
        }
        away = away.normalize();
        companion.getNavigation().startMovingTo(companion.getX() + away.x * WARDEN_FLEE_DISTANCE, companion.getY(), companion.getZ() + away.z * WARDEN_FLEE_DISTANCE, 1.25D);
        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:skill:warden:flee");
        return output("combat:skill:warden:flee", startedAt, mapOutput("distance", WARDEN_FLEE_DISTANCE));
    }
}
