package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import java.util.List;

public final class AttackSkill implements Skill {
    private static final double ATTACK_REACH_SQ = 9.0D; // 3블록
    private static final double SCAN_RANGE = 16.0D;
    private static final int ATTACK_COOLDOWN_TICKS = 10;

    private final String targetType; // "zombie", "cow", "hostile" 등
    private LivingEntity currentTarget;
    private int cooldownTicks;

    public AttackSkill(String targetType) {
        this.targetType = targetType == null ? "hostile" : targetType;
    }

    @Override
    public String name() {
        return "attack";
    }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed("not_server_world");
        }

        // 쿨다운
        if (this.cooldownTicks > 0) {
            this.cooldownTicks--;
            return SkillResult.running("cooldown");
        }

        // 1. 현재 타겟이 죽었으면 제거
        if (this.currentTarget != null && (!this.currentTarget.isAlive() || this.currentTarget.isRemoved())) {
            String killedName = Registries.ENTITY_TYPE.getId(this.currentTarget.getType()).getPath();
            this.currentTarget = null;
            return SkillResult.success("killed " + killedName);
        }

        // 2. 타겟 없으면 찾기
        if (this.currentTarget == null) {
            this.currentTarget = findTarget(companion, serverWorld);
            if (this.currentTarget == null) {
                return SkillResult.failed("target_not_found: " + this.targetType);
            }
        }

        // 3. 타겟까지 이동
        double distSq = companion.squaredDistanceTo(this.currentTarget);
        if (distSq > ATTACK_REACH_SQ) {
            companion.getNavigation().startMovingTo(this.currentTarget, 1.2);
            return SkillResult.running("approaching " + this.targetType);
        }

        // 4. 공격
        companion.getLookControl().lookAt(this.currentTarget, 30.0F, 30.0F);
        companion.swingHand(Hand.MAIN_HAND);
        companion.tryAttack(serverWorld, this.currentTarget);
        this.cooldownTicks = ATTACK_COOLDOWN_TICKS;

        return SkillResult.running("attacking " + this.targetType);
    }

    private LivingEntity findTarget(CompanionEntity companion, ServerWorld world) {
        Box scanBox = companion.getBoundingBox().expand(SCAN_RANGE);
        List<LivingEntity> entities = world.getEntitiesByClass(
            LivingEntity.class, scanBox,
            e -> e.isAlive() && !e.isRemoved() && e != companion && matchesTarget(e)
        );

        return entities.stream()
            .min((a, b) -> Double.compare(companion.squaredDistanceTo(a), companion.squaredDistanceTo(b)))
            .orElse(null);
    }

    private boolean matchesTarget(LivingEntity entity) {
        String entityId = Registries.ENTITY_TYPE.getId(entity.getType()).getPath();

        if ("hostile".equals(this.targetType)) {
            return entity instanceof MobEntity;
        }
        return entityId.contains(this.targetType) || this.targetType.contains(entityId);
    }
}
