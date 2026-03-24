package dev.aicompanion.mod.combat.skill;

import dev.aicompanion.mod.dialogue.skill.AbstractSkill;
import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import dev.aicompanion.mod.dialogue.skill.SkillContext;
import dev.aicompanion.mod.dialogue.skill.SkillResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class SkeletonCombatSkill extends AbstractSkill {
    public static final double SKELETON_APPROACH_ZIGZAG_ANGLE = 30.0D;

    public SkeletonCombatSkill() {
        super("skeleton_combat", "skill:combat:skeleton", SkillCategory.COMBAT, 1);
    }

    @Override
    protected SkillResult doExecute(CompanionEntity companion, SkillContext context) {
        long startedAt = startedAt();
        if (!(resolveTarget(companion, context) instanceof SkeletonEntity skeleton)) {
            return failure("combat:skill:skeleton:missing_target", startedAt, "missing_target");
        }
        companion.setTarget(skeleton);
        boolean hasShield = companion.getMainHandStack().isOf(Items.SHIELD) || companion.getOffHandStack().isOf(Items.SHIELD);
        if (hasShield) {
            companion.swingHand(Hand.OFF_HAND);
            companion.getBehaviorSettings().setLastWorkCycleSummary("combat:skill:skeleton:shield");
            companion.getNavigation().startMovingTo(skeleton, 1.0D);
            return output("combat:skill:skeleton:shield", startedAt, mapOutput("shield", true));
        }
        Vec3d direction = skeleton.getPos().subtract(companion.getPos());
        if (direction.lengthSquared() <= 0.0D) {
            direction = new Vec3d(1.0D, 0.0D, 0.0D);
        }
        direction = direction.normalize();
        double radians = Math.toRadians(SKELETON_APPROACH_ZIGZAG_ANGLE);
        Vec3d zigzag = new Vec3d(
            direction.x * Math.cos(radians) - direction.z * Math.sin(radians),
            0.0D,
            direction.x * Math.sin(radians) + direction.z * Math.cos(radians)
        );
        companion.getNavigation().startMovingTo(companion.getX() + zigzag.x * 4.0D, companion.getY(), companion.getZ() + zigzag.z * 4.0D, 1.15D);
        companion.setYaw((float) MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(-direction.x, direction.z))));
        companion.getBehaviorSettings().setLastWorkCycleSummary("combat:skill:skeleton:zigzag");
        return output("combat:skill:skeleton:zigzag", startedAt, mapOutput("shield", false));
    }
}
