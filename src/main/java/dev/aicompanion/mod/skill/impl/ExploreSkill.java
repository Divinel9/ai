package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import net.minecraft.util.math.BlockPos;

public final class ExploreSkill implements Skill {
    private final BlockPos target;
    private int stuckTicks;
    private BlockPos lastPos;

    public ExploreSkill(CompanionEntity companion, String direction) {
        int dx = 0, dz = 0;
        switch (direction == null ? "" : direction.toLowerCase()) {
            case "north", "북" -> dz = -30;
            case "south", "남" -> dz = 30;
            case "east", "동" -> dx = 30;
            case "west", "서" -> dx = -30;
            default -> {
                // 랜덤 방향
                dx = companion.getRandom().nextInt(60) - 30;
                dz = companion.getRandom().nextInt(60) - 30;
            }
        }
        this.target = companion.getBlockPos().add(dx, 0, dz);
    }

    @Override
    public String name() { return "explore"; }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        double distSq = companion.squaredDistanceTo(target.getX() + 0.5, companion.getY(), target.getZ() + 0.5);

        if (distSq <= 9.0D) {
            return SkillResult.success("explored to " + target.toShortString());
        }

        BlockPos currentPos = companion.getBlockPos();
        if (currentPos.equals(this.lastPos)) {
            this.stuckTicks++;
            if (this.stuckTicks > 100) {
                return SkillResult.failed("stuck while exploring");
            }
        } else {
            this.stuckTicks = 0;
            this.lastPos = currentPos;
        }

        companion.getNavigation().startMovingTo(target.getX() + 0.5, companion.getY(), target.getZ() + 0.5, 1.0);
        return SkillResult.running("exploring toward " + target.toShortString());
    }
}
