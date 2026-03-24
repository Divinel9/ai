package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import net.minecraft.server.network.ServerPlayerEntity;

public final class FollowSkill implements Skill {
    private static final double CLOSE_DISTANCE_SQ = 9.0D;  // 3블록
    private static final double FAR_DISTANCE_SQ = 144.0D;   // 12블록 넘으면 빠르게

    @Override
    public String name() {
        return "follow";
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) {
            return SkillResult.failed("no_owner");
        }

        double distSq = companion.squaredDistanceTo(owner);

        if (distSq <= CLOSE_DISTANCE_SQ) {
            // 가까우면 멈춤 — 하지만 스킬은 계속 RUNNING (follow는 명시적 중단까지 유지)
            companion.getNavigation().stop();
            return SkillResult.running("near owner");
        }

        double speed = distSq > FAR_DISTANCE_SQ ? 1.3 : 1.0;
        companion.getNavigation().startMovingTo(owner, speed);
        return SkillResult.running("following dist=" + Math.round(Math.sqrt(distSq)));
    }
}
