package dev.aicompanion.mod.skill.impl;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.skill.Skill;
import dev.aicompanion.mod.skill.SkillResult;
import net.minecraft.entity.ItemEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import java.util.List;

public final class PickupItemsSkill implements Skill {
    private static final double SCAN_RANGE = 16.0D;
    private static final double PICKUP_RANGE_SQ = 4.0D;

    private int pickedUp;
    private ItemEntity currentTarget;

    @Override
    public String name() { return "pickup_items"; }

    @Override
    public SkillResult tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return SkillResult.failed("not_server_world");
        }

        // 현재 타겟이 사라졌으면 제거
        if (this.currentTarget != null && (this.currentTarget.isRemoved() || !this.currentTarget.isAlive())) {
            this.pickedUp++;
            this.currentTarget = null;
        }

        // 타겟 찾기
        if (this.currentTarget == null) {
            Box box = companion.getBoundingBox().expand(SCAN_RANGE);
            List<ItemEntity> items = serverWorld.getEntitiesByClass(ItemEntity.class, box, ItemEntity::isAlive);
            if (items.isEmpty()) {
                return this.pickedUp > 0
                    ? SkillResult.success("picked up " + this.pickedUp + " items")
                    : SkillResult.failed("no_items_nearby");
            }
            this.currentTarget = items.stream()
                .min((a, b) -> Double.compare(companion.squaredDistanceTo(a), companion.squaredDistanceTo(b)))
                .orElse(null);
        }

        if (this.currentTarget == null) {
            return SkillResult.success("picked up " + this.pickedUp + " items");
        }

        // 이동
        double distSq = companion.squaredDistanceTo(this.currentTarget);
        if (distSq > PICKUP_RANGE_SQ) {
            companion.getNavigation().startMovingTo(this.currentTarget, 1.2);
            return SkillResult.running("approaching item");
        }

        // 줍기 — 엔티티를 컴패니언 위치로 이동시키면 자동 픽업
        this.currentTarget.setPosition(companion.getX(), companion.getY(), companion.getZ());
        this.pickedUp++;
        this.currentTarget = null;

        return SkillResult.running("picking up items " + this.pickedUp);
    }
}
