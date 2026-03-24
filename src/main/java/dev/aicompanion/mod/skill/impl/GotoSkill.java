package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import net.minecraft.util.math.BlockPos;

public final class GotoSkill implements Skill {
    private static final double ARRIVAL_DISTANCE_SQ = 4.0D;
    private static final int STUCK_THRESHOLD_TICKS = 60;

    private final BlockPos target;
    private BlockPos lastPos;
    private int stuckTicks;

    public GotoSkill(int x, int y, int z) {
        this.target = new BlockPos(x, y, z);
    }

    @Override
    public String name() {
        return "goto";
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        double distSq = companion.squaredDistanceTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5);

        if (distSq <= ARRIVAL_DISTANCE_SQ) {
            return SkillResult.success("arrived at " + target.toShortString());
        }

        // 막힘 감지
        BlockPos currentPos = companion.getBlockPos();
        if (currentPos.equals(this.lastPos)) {
            this.stuckTicks++;
            if (this.stuckTicks > STUCK_THRESHOLD_TICKS) {
                return SkillResult.failed("stuck");
            }
        } else {
            this.stuckTicks = 0;
            this.lastPos = currentPos;
        }

        companion.getNavigation().startMovingTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.0);
        return SkillResult.running("moving to " + target.toShortString() + " dist=" + Math.round(Math.sqrt(distSq)));
    }
}
